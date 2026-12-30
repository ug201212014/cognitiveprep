#!/usr/bin/env python3
"""
CognitivePrep — Automated Daily Multi-Agent AI Content Pipeline

Supports FREE AI tiers out of the box (no paid SDK or pip dependencies required):
  - GEMINI_API_KEY      -> Google AI Studio free tier (gemini-3.5-flash-lite)
  - GROQ_API_KEY        -> Groq free tier (llama-3.3-70b-versatile)
  - OPENROUTER_API_KEY  -> OpenRouter free models

Every generated concept/question passes through a 5-role Agent Council before publishing:
  1. AuthorAgent            - Drafts bilingual (English + Hindi) concept + MCQ quiz
  2. FactCheckerAgent       - Audits factual accuracy & answer-key validity
  3. BeginnerClarityAgent   - Checks zero-background readability & difficulty tag
  4. BilingualReviewerAgent - Checks natural EN + HI (Devanagari) parity & grammar
  5. GatekeeperAgent        - Publishes ONLY if ALL reviewers return pass=true (score >= 8.0)

Rejected drafts get up to MAX_REVISIONS feedback loops back to AuthorAgent;
if still failing, they are logged in content/audit_log.json and NEVER published.
"""

from __future__ import annotations

import argparse
import datetime as dt
import http.client
import json
import os
import re
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any

SUBJECTS = ["political_science", "geography", "sociology"]
DIFFICULTIES = ["easy", "medium", "hard"]
MAX_REVISIONS = 2
MIN_AVG_SCORE = 8.0

ROOT = Path(__file__).resolve().parent.parent
FEED_PATH = ROOT / "content" / "feed.json"
ASSETS_FEED_PATH = ROOT / "app" / "src" / "main" / "assets" / "starter_feed.json"
AUDIT_LOG_PATH = ROOT / "content" / "audit_log.json"


# ---------------------------------------------------------------------------
# Free LLM Provider Router (pure stdlib)
# ---------------------------------------------------------------------------

def call_llm(system_prompt: str, user_prompt: str, temperature: float = 0.3) -> str:
    """Calls whichever free AI provider key is configured in environment."""
    if os.getenv("GEMINI_API_KEY"):
        return _call_gemini(system_prompt, user_prompt, temperature)
    if os.getenv("GROQ_API_KEY"):
        return _call_openai_compat(
            url="https://api.groq.com/openai/v1/chat/completions",
            api_key=os.environ["GROQ_API_KEY"],
            model=os.getenv("GROQ_MODEL", "llama-3.3-70b-versatile"),
            system_prompt=system_prompt,
            user_prompt=user_prompt,
            temperature=temperature,
        )
    if os.getenv("OPENROUTER_API_KEY"):
        return _call_openai_compat(
            url="https://openrouter.ai/api/v1/chat/completions",
            api_key=os.environ["OPENROUTER_API_KEY"],
            model=os.getenv("OPENROUTER_MODEL", "google/gemma-3-27b-it:free"),
            system_prompt=system_prompt,
            user_prompt=user_prompt,
            temperature=temperature,
        )
    raise RuntimeError(
        "No free AI API key found. Set GEMINI_API_KEY, GROQ_API_KEY, or OPENROUTER_API_KEY."
    )


def _call_gemini(system_prompt: str, user_prompt: str, temperature: float) -> str:
    api_key = os.environ["GEMINI_API_KEY"]
    model = os.getenv("GEMINI_MODEL", "gemini-3.5-flash-lite")
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={api_key}"
    payload = {
        "system_instruction": {"parts": [{"text": system_prompt}]},
        "contents": [{"role": "user", "parts": [{"text": user_prompt}]}],
        "generationConfig": {
            "temperature": temperature,
            "responseMimeType": "application/json",
        },
    }
    data = _post_json(url, payload, {})
    try:
        text = data["candidates"][0]["content"]["parts"][0]["text"]
    except (KeyError, IndexError, TypeError) as exc:
        raise RuntimeError(f"Unexpected Gemini response shape: {str(data)[:300]}") from exc
    if not isinstance(text, str) or not text.strip():
        raise RuntimeError("Gemini returned empty response text")
    return text


def _call_openai_compat(
    url: str,
    api_key: str,
    model: str,
    system_prompt: str,
    user_prompt: str,
    temperature: float,
) -> str:
    payload = {
        "model": model,
        "temperature": temperature,
        "messages": [
            {"role": "system", "content": system_prompt},
            {"role": "user", "content": user_prompt},
        ],
        "response_format": {"type": "json_object"},
    }
    headers = {"Authorization": f"Bearer {api_key}"}
    data = _post_json(url, payload, headers)
    try:
        text = data["choices"][0]["message"]["content"]
    except (KeyError, IndexError, TypeError) as exc:
        raise RuntimeError(f"Unexpected LLM response shape: {str(data)[:300]}") from exc
    if not isinstance(text, str) or not text.strip():
        raise RuntimeError("LLM returned empty response text")
    return text


def _post_json(url: str, payload: dict[str, Any], extra_headers: dict[str, str]) -> dict[str, Any]:
    headers = {"Content-Type": "application/json", **extra_headers}
    body_bytes = json.dumps(payload).encode("utf-8")
    last_err: Exception | None = None
    for attempt in range(4):
        req = urllib.request.Request(url, data=body_bytes, headers=headers, method="POST")
        try:
            with urllib.request.urlopen(req, timeout=60) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except urllib.error.HTTPError as exc:
            body = exc.read().decode("utf-8", errors="replace")
            last_err = RuntimeError(f"LLM API HTTP {exc.code}: {body[:400]}")
            if exc.code in (429, 500, 502, 503, 504) and attempt < 3:
                wait = 3 * (2 ** attempt)
                print(f"   [RETRY] HTTP {exc.code} — waiting {wait}s (attempt {attempt + 1}/3)...")
                time.sleep(wait)
                continue
            raise last_err from exc
        except (urllib.error.URLError, TimeoutError, http.client.IncompleteRead) as exc:
            last_err = RuntimeError(f"Transient network error: {exc}")
            if attempt < 3:
                wait = 3 * (2 ** attempt)
                print(f"   [RETRY] {exc} — waiting {wait}s (attempt {attempt + 1}/3)...")
                time.sleep(wait)
                continue
            raise last_err from exc
    raise last_err or RuntimeError("LLM request failed after retries")


def parse_json_object(raw: str) -> dict[str, Any]:
    cleaned = raw.strip()
    cleaned = re.sub(r"^```(?:json)?\s*", "", cleaned)
    cleaned = re.sub(r"\s*```$", "", cleaned)
    parsed = json.loads(cleaned)
    if not isinstance(parsed, dict):
        raise ValueError(f"Expected JSON object, got {type(parsed).__name__}")
    return parsed


# ---------------------------------------------------------------------------
# 5-Role Multi-Agent Verification Council
# ---------------------------------------------------------------------------

AUTHOR_SYSTEM = """You are the AuthorAgent for CognitivePrep, an educational app teaching
complete beginners Political Science, Geography, and Sociology in BOTH English and Hindi (Devanagari).
Output ONLY a valid JSON object matching this exact schema:
{
  "id": "<string>",
  "subject": "<political_science|geography|sociology>",
  "dayIndex": <1|2|3|4>,
  "difficulty": "<easy|medium|hard>",
  "termEn": "<string>",
  "termHi": "<Devanagari string>",
  "definitionEn": "<clear 1-2 sentence beginner definition>",
  "definitionHi": "<natural Hindi equivalent>",
  "exampleEn": "<concrete everyday India/global example>",
  "exampleHi": "<natural Hindi equivalent>",
  "takeawayEn": "<punchy max 14-word memory hook>",
  "takeawayHi": "<punchy Hindi memory hook>",
  "quiz": {
    "questionEn": "<conceptual MCQ testing understanding>",
    "questionHi": "<natural Hindi equivalent>",
    "optionsEn": ["<A>", "<B>", "<C>", "<D>"],
    "optionsHi": ["<A in Hindi>", "<B in Hindi>", "<C in Hindi>", "<D in Hindi>"],
    "correctIndex": <0|1|2|3>,
    "explanationEn": "<1-2 sentences why correct>",
    "explanationHi": "<natural Hindi equivalent>"
  }
}"""

FACT_CHECKER_SYSTEM = """You are the FactCheckerAgent. Audit the given concept and MCQ for
100% factual accuracy, unambiguous question phrasing, zero hallucinations, and verify that
quiz.correctIndex genuinely points to the single correct option in BOTH English and Hindi.
Output ONLY JSON: {"agent":"fact_checker","pass":true|false,"score":0-10,"issues":["..."],"notes":"..."}"""

CLARITY_SYSTEM = """You are the BeginnerClarityAgent. Audit the concept assuming the reader
has NEVER studied this subject before. Check that jargon is explained simply, the real-life
example is relatable, the takeaway is crisp (<=15 words), and the difficulty tag (easy/medium/hard) fits.
Output ONLY JSON: {"agent":"beginner_clarity","pass":true|false,"score":0-10,"issues":["..."],"notes":"..."}"""

BILINGUAL_SYSTEM = """You are the BilingualReviewerAgent. Audit English and Hindi (Devanagari)
parity, grammar, natural phrasing, and ensure optionsHi[i] matches optionsEn[i] accurately with no
broken transliteration or mixed-up option order.
Output ONLY JSON: {"agent":"bilingual_reviewer","pass":true|false,"score":0-10,"issues":["..."],"notes":"..."}"""


def author_draft(
    subject: str,
    difficulty: str,
    day_index: int,
    concept_id: str,
    existing_terms: list[str],
    feedback: list[str] | None = None,
    previous_draft: dict[str, Any] | None = None,
) -> dict[str, Any]:
    if feedback and previous_draft:
        prompt = (
            f"Revise this draft to fix EVERY reviewer issue listed below.\n"
            f"Previous draft:\n{json.dumps(previous_draft, ensure_ascii=False)}\n\n"
            f"Reviewer issues:\n- " + "\n- ".join(feedback)
        )
    else:
        prompt = (
            f"Create ONE fresh {difficulty} concept for subject '{subject}' "
            f"(id='{concept_id}', dayIndex={day_index}).\n"
            f"Do NOT duplicate any of these existing terms: {existing_terms}"
        )
    draft = parse_json_object(call_llm(AUTHOR_SYSTEM, prompt, temperature=0.4))
    # Pin immutable identity/scheduling metadata so LLM drift can never corrupt IDs
    draft["id"] = concept_id
    draft["subject"] = subject
    draft["dayIndex"] = day_index
    draft["difficulty"] = difficulty
    return draft


def run_reviewer(system_prompt: str, concept: dict[str, Any], expected_agent: str) -> dict[str, Any]:
    result = parse_json_object(
        call_llm(system_prompt, json.dumps(concept, ensure_ascii=False), temperature=0.1)
    )
    result["agent"] = expected_agent
    result["pass"] = bool(result.get("pass", False))
    try:
        score = float(result.get("score", 0.0))
    except (TypeError, ValueError):
        score = 0.0
    result["score"] = max(0.0, min(10.0, score))
    raw_issues = result.get("issues")
    result["issues"] = [str(i) for i in raw_issues] if isinstance(raw_issues, list) else []
    result["notes"] = str(result.get("notes") or "")
    return result


def validate_schema(concept: dict[str, Any], existing_terms_lower: set[str]) -> list[str]:
    issues: list[str] = []
    required_str = [
        "id", "subject", "difficulty",
        "termEn", "termHi", "definitionEn", "definitionHi",
        "exampleEn", "exampleHi", "takeawayEn", "takeawayHi",
    ]
    for key in required_str:
        val = concept.get(key)
        if not isinstance(val, str) or not val.strip():
            issues.append(f"Missing or empty string field: {key}")

    day_idx = concept.get("dayIndex")
    if not isinstance(day_idx, int) or day_idx not in (1, 2, 3, 4):
        issues.append("dayIndex must be an integer 1..4.")

    term_en = str(concept.get("termEn") or "").strip().lower()
    if term_en and term_en in existing_terms_lower:
        issues.append(f"Duplicate concept termEn: '{concept.get('termEn')}' already exists.")

    quiz = concept.get("quiz")
    if not isinstance(quiz, dict):
        issues.append("Missing or invalid quiz object.")
        return issues

    for qkey in ("questionEn", "questionHi", "explanationEn", "explanationHi"):
        val = quiz.get(qkey)
        if not isinstance(val, str) or not val.strip():
            issues.append(f"Missing or empty quiz field: {qkey}")

    opts_en = quiz.get("optionsEn")
    opts_hi = quiz.get("optionsHi")
    if (
        not isinstance(opts_en, list)
        or len(opts_en) != 4
        or not all(isinstance(o, str) and o.strip() for o in opts_en)
    ):
        issues.append("quiz.optionsEn must contain exactly 4 non-empty strings.")
    if (
        not isinstance(opts_hi, list)
        or len(opts_hi) != 4
        or not all(isinstance(o, str) and o.strip() for o in opts_hi)
    ):
        issues.append("quiz.optionsHi must contain exactly 4 non-empty strings.")

    idx = quiz.get("correctIndex")
    if not isinstance(idx, int) or isinstance(idx, bool) or idx not in (0, 1, 2, 3):
        issues.append("quiz.correctIndex must be an integer 0..3.")
    if concept.get("subject") not in SUBJECTS:
        issues.append(f"Invalid subject: {concept.get('subject')}")
    if concept.get("difficulty") not in DIFFICULTIES:
        issues.append(f"Invalid difficulty: {concept.get('difficulty')}")
    return issues


def gatekeeper_decide(reviews: list[dict[str, Any]], schema_issues: list[str]) -> tuple[bool, float, str]:
    if schema_issues:
        return False, 0.0, "Schema failed: " + "; ".join(schema_issues)
    all_passed = all(r["pass"] for r in reviews)
    avg_score = round(sum(r["score"] for r in reviews) / max(len(reviews), 1), 2)
    approved = all_passed and avg_score >= MIN_AVG_SCORE
    summary = (
        f"Approved by all {len(reviews)} agents (avg {avg_score}/10)."
        if approved
        else f"Blocked (avg {avg_score}/10; passed={sum(r['pass'] for r in reviews)}/{len(reviews)})."
    )
    return approved, avg_score, summary


def produce_verified_concept(
    subject: str,
    difficulty: str,
    day_index: int,
    concept_id: str,
    existing_terms: list[str],
) -> tuple[dict[str, Any] | None, dict[str, Any]]:
    feedback: list[str] | None = None
    draft: dict[str, Any] | None = None
    attempts: list[dict[str, Any]] = []
    existing_lower = {t.strip().lower() for t in existing_terms}

    for attempt in range(1, MAX_REVISIONS + 2):
        draft = author_draft(subject, difficulty, day_index, concept_id, existing_terms, feedback, draft)
        schema_issues = validate_schema(draft, existing_lower)
        # Skip expensive reviewer LLM calls when structural schema or duplicate check failed
        if schema_issues:
            reviews: list[dict[str, Any]] = []
        else:
            reviews = [
                run_reviewer(FACT_CHECKER_SYSTEM, draft, "fact_checker"),
                run_reviewer(CLARITY_SYSTEM, draft, "beginner_clarity"),
                run_reviewer(BILINGUAL_SYSTEM, draft, "bilingual_reviewer"),
            ]
        approved, avg_score, summary = gatekeeper_decide(reviews, schema_issues)
        attempts.append({
            "attempt": attempt,
            "approved": approved,
            "avgScore": avg_score,
            "schemaIssues": schema_issues,
            "reviews": reviews,
            "gatekeeper": summary,
        })
        if approved:
            today = dt.date.today().isoformat()
            draft["verification"] = {
                "status": "APPROVED",
                "verifiedBy": ["fact_checker", "beginner_clarity", "bilingual_reviewer", "gatekeeper"],
                "score": avg_score,
                "notes": summary,
                "verifiedAt": today,
            }
            return draft, {"id": concept_id, "subject": subject, "finalStatus": "APPROVED", "attempts": attempts}

        feedback = list(schema_issues)
        for r in reviews:
            if not r["pass"] or r["score"] < MIN_AVG_SCORE:
                feedback.extend([f"[{r['agent']}] {iss}" for iss in r["issues"]])
                if not r["issues"] and r["notes"]:
                    feedback.append(f"[{r['agent']}] {r['notes']}")
        if not feedback:
            feedback.append("Improve clarity, factual precision, and natural English/Hindi parity.")

    return None, {"id": concept_id, "subject": subject, "finalStatus": "REJECTED", "attempts": attempts}


# ---------------------------------------------------------------------------
# Entrypoint
# ---------------------------------------------------------------------------

def load_json_list(path: Path) -> list[dict[str, Any]]:
    if not path.exists():
        return []
    data = json.loads(path.read_text(encoding="utf-8"))
    if isinstance(data, list):
        return [item for item in data if isinstance(item, dict)]
    if isinstance(data, dict):
        return [data]
    return []


def save_json(path: Path, data: Any) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(path.suffix + ".tmp")
    tmp.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    tmp.replace(path)


def next_id(prefix: str, existing: list[dict[str, Any]]) -> str:
    nums = []
    for item in existing:
        m = re.match(rf"^{prefix}-(\d+)$", str(item.get("id", "")))
        if m:
            nums.append(int(m.group(1)))
    return f"{prefix}-{(max(nums) if nums else 0) + 1:03d}"


def main() -> int:
    parser = argparse.ArgumentParser(description="CognitivePrep Multi-Agent Daily Content Pipeline")
    parser.add_argument("--count-per-subject", type=int, default=1, help="New concepts per subject")
    parser.add_argument("--sync-assets", action="store_true", help="Copy updated feed into Android assets")
    parser.add_argument("--dry-run", action="store_true", help="Print plan without calling LLM API")
    args = parser.parse_args()

    feed = load_json_list(FEED_PATH)
    audit_log = load_json_list(AUDIT_LOG_PATH)
    prefix_map = {"political_science": "pol", "geography": "geo", "sociology": "soc"}

    if args.dry_run:
        print(f"[DRY RUN] Existing published concepts: {len(feed)}")
        print(f"[DRY RUN] Would generate & verify {args.count_per_subject} per subject across {SUBJECTS}.")
        return 0

    published_count = 0
    rejected_count = 0
    error_count = 0

    for subject in SUBJECTS:
        existing_terms = [str(c.get("termEn", "")) for c in feed if c.get("subject") == subject and c.get("termEn")]
        for i in range(args.count_per_subject):
            difficulty = DIFFICULTIES[(len(existing_terms) + i) % len(DIFFICULTIES)]
            day_index = ((len(existing_terms) + i) % 4) + 1
            cid = next_id(prefix_map[subject], feed)
            print(f"-> Drafting & verifying {cid} ({subject}, {difficulty}, day {day_index})...")
            try:
                verified, record = produce_verified_concept(subject, difficulty, day_index, cid, existing_terms)
            except Exception as exc:
                error_count += 1
                print(f"   [ERROR] {cid} skipped due to runtime error: {exc}")
                audit_log.append({
                    "id": cid,
                    "subject": subject,
                    "finalStatus": "ERROR",
                    "error": str(exc)[:400],
                    "timestamp": dt.datetime.now(dt.timezone.utc).isoformat(),
                })
                save_json(AUDIT_LOG_PATH, audit_log)
                continue

            record["timestamp"] = dt.datetime.now(dt.timezone.utc).isoformat()
            audit_log.append(record)
            if verified:
                feed.append(verified)
                existing_terms.append(verified["termEn"])
                published_count += 1
                print(f"   [PUBLISHED] {cid}: {verified['termEn']} ({verified['verification']['score']}/10)")
                save_json(FEED_PATH, feed)
            else:
                rejected_count += 1
                print(f"   [BLOCKED] {cid} failed multi-agent verification and was NOT published.")
            save_json(AUDIT_LOG_PATH, audit_log)

    save_json(FEED_PATH, feed)
    save_json(AUDIT_LOG_PATH, audit_log)
    if args.sync_assets:
        save_json(ASSETS_FEED_PATH, feed)

    print(f"Done. Published={published_count}, Blocked={rejected_count}, Errors={error_count}, Total Feed={len(feed)}")
    return 0 if (published_count > 0 or error_count == 0) else 1


if __name__ == "__main__":
    sys.exit(main())
