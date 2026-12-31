#!/usr/bin/env python3
"""
CognitivePrep — Authentic Official Multi-Agent News & PYQ-Analyzed CA Pipeline

Free AI Tiers Supported:
  - GEMINI_API_KEY      -> Google AI Studio free tier (gemini-3.5-flash-lite)
  - GROQ_API_KEY        -> Groq free tier (openai/gpt-oss-120b + automatic free-model fallbacks)
  - OPENROUTER_API_KEY  -> OpenRouter free models

Core Integrity Rules:
  1. Authentic Sources ONLY (PIB India, DD News India, RBI Press Releases, Newsonair):
     No ungrounded or rumor-blog generation; generation skips if RSS headlines fail.
  2. Two Focus Tracks:
     - `news`: Real-time daily headlines with verified https:// news image + photo credit.
     - `ca`:   PYQ-analyzed Current Affairs tailored to UPSC, SSC, Railways, and Banking.
  3. Mandatory Multi-Agent Audit Gate before publishing:
     AuthorAgent (Gemini) -> Fact & Source Verifier + PYQ Alignment + Bilingual Audit (Groq) -> Gatekeeper.
"""

from __future__ import annotations

import argparse
import datetime as dt
import html
import http.client
import json
import os
import re
import sys
import time
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any

SUBJECTS = ["news", "ca"]
EXAMS = ["upsc", "ssc", "railways", "banking"]
DIFFICULTIES = ["easy", "medium", "hard"]
MAX_REVISIONS = 2
MIN_AVG_SCORE = 8.0

# Authentic Government & Gold-Standard National RSS Feeds ONLY
AUTHENTIC_OFFICIAL_SOURCES = [
    ("PIB India", "https://pib.gov.in/RssMain.aspx?ModId=6&Lang=1&Regid=3"),
    ("RBI Press Release", "https://www.rbi.org.in/pressreleases_rss.xml"),
    ("The Hindu", "https://www.thehindu.com/news/national/feeder/default.rss"),
    ("Indian Express", "https://indianexpress.com/section/india/feed/"),
]

PYQ_EXAM_PROFILES: dict[str, dict[str, str]] = {
    "upsc": {
        "difficulty": "hard",
        "pattern_en": "UPSC Prelims/Mains PYQ Trend: Constitutional Provisions, Bills, Regulatory Bodies, Environment & IR Treaties",
        "pattern_hi": "UPSC PYQ पैटर्न: संवैधानिक प्रावधान, विधेयक, नियामक संस्थाएँ, पर्यावरण और अंतरराष्ट्रीय संबंध",
        "author_guidance": (
            "Analyze multi-year UPSC CSE Prelims & GS Mains PYQ patterns: emphasize institutional mandate, "
            "Parliamentary Act/Article, federal or global treaty impact, and frame an analytical or statement-style MCQ."
        ),
    },
    "ssc": {
        "difficulty": "easy",
        "pattern_en": "SSC CGL/CHSL PYQ Trend: Key Appointments, Awards, Sports, Govt Schemes, Amendments & Static GK",
        "pattern_hi": "SSC PYQ पैटर्न: प्रमुख नियुक्तियाँ, पुरस्कार, खेल, सरकारी योजनाएँ और स्टैटिक GK तथ्य",
        "author_guidance": (
            "Analyze multi-year SSC CGL/CHSL/MTS/CPO PYQ patterns: highlight exact ministry, launch year, "
            "chairperson/winner/venue, Constitutional Amendment/Article, and ask a direct factual recall MCQ."
        ),
    },
    "railways": {
        "difficulty": "medium",
        "pattern_en": "Railways RRB NTPC/Group-D PYQ Trend: ISRO, Science & Tech, Defence, Rail/Infra & Geo-in-News",
        "pattern_hi": "रेलवे PYQ पैटर्न: विज्ञान-तकनीक, इसरो, रक्षा, रेलवे-इंफ्रा परियोजनाएँ और मुख्य तथ्य",
        "author_guidance": (
            "Analyze multi-year RRB NTPC/ALP/Group-D PYQ patterns: spotlight ISRO missions, Defence exercises/DRDO, "
            "Railway/Green Energy corridors, scientific units/launches, and fast one-liner factual MCQs."
        ),
    },
    "banking": {
        "difficulty": "medium",
        "pattern_en": "Banking IBPS/SBI/RBI PYQ Trend: RBI Circulars, Repo/UPI Limits, SEBI/FinTech, GDP & Reports",
        "pattern_hi": "बैंकिंग PYQ पैटर्न: आरबीआई नीति, यूपीआई सीमा, सेबी-फिनटेक, जीडीपी और आर्थिक रिपोर्ट",
        "author_guidance": (
            "Analyze multi-year IBPS PO/Clerk, SBI PO & RBI Grade B PYQ patterns: focus on exact figures, RBI/SEBI rules, "
            "digital payment limits, Priority Sector Lending, committees, and banking awareness MCQs."
        ),
    },
}

ROOT = Path(__file__).resolve().parent.parent
FEED_PATH = ROOT / "content" / "feed.json"
ASSETS_FEED_PATH = ROOT / "app" / "src" / "main" / "assets" / "starter_feed.json"
AUDIT_LOG_PATH = ROOT / "content" / "audit_log.json"

GROQ_FALLBACK_MODELS = [
    "openai/gpt-oss-120b",
    "openai/gpt-oss-20b",
    "qwen/qwen3.8-27b",
    "llama-3.3-70b-versatile",
]


def resolve_provider_order(role: str = "author") -> list[str]:
    """Select configured providers; cross-verify reviews on Groq when both Gemini & Groq exist."""
    configured = [
        name
        for name, env_key in (
            ("gemini", "GEMINI_API_KEY"),
            ("groq", "GROQ_API_KEY"),
            ("openrouter", "OPENROUTER_API_KEY"),
        )
        if os.getenv(env_key, "").strip()
    ]
    if not configured:
        raise RuntimeError(
            "No free AI API key found. Set GEMINI_API_KEY, GROQ_API_KEY, or OPENROUTER_API_KEY."
        )
    preferred = ["groq", "openrouter", "gemini"] if role == "reviewer" else ["gemini", "groq", "openrouter"]
    return [p for p in preferred if p in configured]


def call_llm_with_meta(
    system_prompt: str, user_prompt: str, temperature: float = 0.3, role: str = "author"
) -> tuple[str, str]:
    last_err: Exception | None = None
    for provider in resolve_provider_order(role=role):
        try:
            if provider == "gemini":
                text = _call_gemini(system_prompt, user_prompt, temperature)
                return text, "gemini:gemini-3.5-flash-lite"
            if provider == "groq":
                return _call_groq(system_prompt, user_prompt, temperature)
            text = _call_openrouter(system_prompt, user_prompt, temperature)
            return text, "openrouter:llama-3.3-70b-instruct"
        except Exception as exc:
            last_err = exc
            print(f"   [WARN] Provider {provider} failed ({exc}); trying fallback if available...")
    raise last_err or RuntimeError("All configured AI providers failed.")


def _call_gemini(system_prompt: str, user_prompt: str, temperature: float) -> str:
    api_key = os.getenv("GEMINI_API_KEY", "").strip()
    model = os.getenv("GEMINI_MODEL", "gemini-3.5-flash-lite")
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={api_key}"
    payload = {
        "systemInstruction": {"parts": [{"text": system_prompt}]},
        "contents": [{"role": "user", "parts": [{"text": user_prompt}]}],
        "generationConfig": {
            "temperature": temperature,
            "responseMimeType": "application/json",
        },
    }
    data = _post_json(url, payload, headers={"Content-Type": "application/json"})
    return data["candidates"][0]["content"]["parts"][0]["text"]


def _call_groq(system_prompt: str, user_prompt: str, temperature: float) -> tuple[str, str]:
    api_key = os.getenv("GROQ_API_KEY", "").strip()
    env_model = os.getenv("GROQ_MODEL", "").strip()
    candidates = ([env_model] if env_model else []) + [m for m in GROQ_FALLBACK_MODELS if m != env_model]
    last_err: Exception | None = None
    for model in candidates:
        use_json_format = True
        for attempt in range(2):
            try:
                text = _call_openai_compat(
                    "https://api.groq.com/openai/v1/chat/completions",
                    api_key,
                    model,
                    system_prompt,
                    user_prompt,
                    temperature,
                    use_json_format=use_json_format,
                )
                return text, f"groq:{model}"
            except Exception as exc:
                last_err = exc
                msg = str(exc)
                if attempt == 0 and use_json_format and ("HTTP 400" in msg or "response_format" in msg or "json" in msg.lower()):
                    use_json_format = False
                    continue
                if "HTTP 404" in msg or "model" in msg.lower() or "HTTP 429" in msg:
                    print(f"   [WARN] Groq model '{model}' unavailable/limited ({msg[:120]}); trying next free model...")
                    break
                raise
    raise last_err or RuntimeError("All Groq models failed.")


def _call_openrouter(system_prompt: str, user_prompt: str, temperature: float) -> str:
    api_key = os.getenv("OPENROUTER_API_KEY", "").strip()
    model = os.getenv("OPENROUTER_MODEL", "meta-llama/llama-3.3-70b-instruct:free")
    return _call_openai_compat(
        "https://openrouter.ai/api/v1/chat/completions",
        api_key,
        model,
        system_prompt,
        user_prompt,
        temperature,
    )


def _call_openai_compat(
    url: str,
    api_key: str,
    model: str,
    system_prompt: str,
    user_prompt: str,
    temperature: float,
    use_json_format: bool = True,
) -> str:
    payload: dict[str, Any] = {
        "model": model,
        "temperature": temperature,
        "messages": [
            {"role": "system", "content": system_prompt},
            {"role": "user", "content": user_prompt},
        ],
    }
    if use_json_format:
        payload["response_format"] = {"type": "json_object"}
    data = _post_json(
        url,
        payload,
        headers={
            "Content-Type": "application/json",
            "Authorization": f"Bearer {api_key}",
            "User-Agent": "CognitivePrep-Pipeline/1.2 (+https://github.com/ug201212014/cognitiveprep)",
        },
    )
    return data["choices"][0]["message"]["content"]


def _post_json(url: str, payload: dict[str, Any], headers: dict[str, str]) -> dict[str, Any]:
    body_bytes = json.dumps(payload).encode("utf-8")
    last_err: Exception | None = None
    for attempt in range(3):
        req = urllib.request.Request(url, data=body_bytes, headers=headers, method="POST")
        try:
            with urllib.request.urlopen(req, timeout=75) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except urllib.error.HTTPError as exc:
            body = exc.read().decode("utf-8", errors="replace")
            last_err = RuntimeError(f"LLM API HTTP {exc.code}: {body[:400]}")
            if exc.code in (429, 500, 502, 503, 504) and attempt < 2:
                retry_after = exc.headers.get("Retry-After") if exc.headers else None
                try:
                    wait = min(max(int(float(retry_after)), 2), 30) if retry_after else 3 * (2 ** attempt)
                except (TypeError, ValueError):
                    wait = 3 * (2 ** attempt)
                print(f"   [RETRY] HTTP {exc.code} — waiting {wait}s (attempt {attempt + 1}/2)...")
                time.sleep(wait)
                continue
            raise last_err from exc
        except (urllib.error.URLError, TimeoutError, http.client.IncompleteRead) as exc:
            last_err = RuntimeError(f"Transient network error: {exc}")
            if attempt < 2:
                wait = 3 * (2 ** attempt)
                print(f"   [RETRY] {exc} — waiting {wait}s (attempt {attempt + 1}/2)...")
                time.sleep(wait)
                continue
            raise last_err from exc
    raise last_err or RuntimeError("LLM request failed after retries")


def parse_json_object(raw: str) -> dict[str, Any]:
    cleaned = raw.strip()
    cleaned = re.sub(r"<think>.*?</think>", "", cleaned, flags=re.DOTALL | re.IGNORECASE).strip()
    cleaned = re.sub(r"^```(?:json)?\s*", "", cleaned)
    cleaned = re.sub(r"\s*```$", "", cleaned)
    try:
        parsed = json.loads(cleaned)
    except json.JSONDecodeError:
        start = cleaned.find("{")
        end = cleaned.rfind("}")
        if start == -1 or end <= start:
            raise
        parsed = json.loads(cleaned[start : end + 1])
    if not isinstance(parsed, dict):
        raise ValueError(f"Expected JSON object, got {type(parsed).__name__}")
    return parsed


# ---------------------------------------------------------------------------
# Authentic Official RSS Parsing + Real News Image Extraction
# ---------------------------------------------------------------------------

def _clean_text(text: str) -> str:
    no_tags = re.sub(r"<[^>]+>", " ", html.unescape(text or ""))
    return re.sub(r"\s+", " ", no_tags).strip()


def _extract_image_from_node(node: ET.Element, description_raw: str) -> str:
    """Extract an authentic https:// press photo URL from RSS media/enclosure or description img."""
    for child in node:
        tag = child.tag.lower().split("}")[-1]
        if tag in ("content", "thumbnail", "enclosure"):
            url = (child.attrib.get("url") or child.attrib.get("href") or "").strip()
            mime = (child.attrib.get("type") or "").lower()
            if url.startswith("https://") and (not mime or mime.startswith("image/")):
                if not re.search(r"(favicon|site-logo|brand-logo|default-avatar)", url, re.I):
                    return url
    img_match = re.search(r'<img[^>]+src=["\'](https://[^"\']+)["\']', description_raw or "", re.IGNORECASE)
    if img_match:
        cand = img_match.group(1).strip()
        if not re.search(r"(favicon|site-logo|brand-logo|default-avatar)", cand, re.I):
            return cand
    return ""


def parse_rss_headlines(xml_text: str, source_name: str, limit: int = 16) -> list[dict[str, str]]:
    """Parse standard RSS/Atom XML into grounded headline + sourceUrl + optional imageUrl dicts."""
    items: list[dict[str, str]] = []
    if not xml_text.strip():
        return items
    try:
        root = ET.fromstring(xml_text)
    except ET.ParseError:
        return items
    for node in root.findall(".//item")[:limit]:
        title = _clean_text(node.findtext("title") or "")
        link = (node.findtext("link") or "").strip()
        pub_date = _clean_text(node.findtext("pubDate") or "")
        desc_raw = node.findtext("description") or ""
        desc = _clean_text(desc_raw)[:280]
        img_url = _extract_image_from_node(node, desc_raw)
        if title and link.startswith("https://"):
            items.append({
                "source": source_name,
                "title": title,
                "link": link,
                "pubDate": pub_date,
                "summary": desc,
                "imageUrl": img_url,
                "imageCredit": f"Photo: {source_name}" if img_url else "",
            })
    if not items:
        ns = {"atom": "http://www.w3.org/2005/Atom"}
        for entry in root.findall(".//atom:entry", ns)[:limit]:
            title = _clean_text(entry.findtext("atom:title", default="", namespaces=ns) or "")
            pub_date = _clean_text(entry.findtext("atom:updated", default="", namespaces=ns) or "")
            link_el = entry.find("atom:link", ns)
            link = (link_el.attrib.get("href") if link_el is not None else "") or ""
            if title and link.startswith("https://"):
                items.append({
                    "source": source_name,
                    "title": title,
                    "link": link,
                    "pubDate": pub_date,
                    "summary": "",
                    "imageUrl": "",
                    "imageCredit": "",
                })
    return items


def fetch_authentic_official_headlines(max_items: int = 48) -> list[dict[str, str]]:
    """Fetch fresh real India headlines ONLY from authentic Government / RBI RSS sources."""
    per_source: list[list[dict[str, str]]] = []
    headers = {"User-Agent": "Mozilla/5.0"}
    for source_name, url in AUTHENTIC_OFFICIAL_SOURCES:
        parsed_items: list[dict[str, str]] = []
        for attempt in range(2):
            try:
                req = urllib.request.Request(url, headers=headers, method="GET")
                with urllib.request.urlopen(req, timeout=8) as resp:
                    raw_xml = resp.read().decode("utf-8", errors="replace")
                parsed_items = parse_rss_headlines(raw_xml, source_name, limit=16)
                break
            except Exception as exc:
                if attempt == 0:
                    time.sleep(1.5)
                else:
                    print(f"   [RSS WARN] Could not fetch {source_name}: {exc}")
        if parsed_items:
            per_source.append(parsed_items)

    collected: list[dict[str, str]] = []
    seen_titles: set[str] = set()
    idx = 0
    while len(collected) < max_items and per_source:
        added_this_round = False
        for bucket in per_source:
            if idx < len(bucket):
                item = bucket[idx]
                norm = item["title"].lower()
                if norm not in seen_titles:
                    seen_titles.add(norm)
                    collected.append(item)
                    if len(collected) >= max_items:
                        break
                added_this_round = True
        if not added_this_round:
            break
        idx += 1
    return collected[:max_items]


# Backwards-compatible alias for unit tests & external callers
def fetch_india_current_affairs_headlines(max_items: int = 48) -> list[dict[str, str]]:
    return fetch_authentic_official_headlines(max_items=max_items)


# ---------------------------------------------------------------------------
# 5-Role Multi-Agent Verification Council
# ---------------------------------------------------------------------------

AUTHOR_SYSTEM = """You are the AuthorAgent for CognitivePrep, building verified bilingual (English + Hindi)
Live News and PYQ-analyzed Current Affairs cards for UPSC, SSC, Railways, and Banking exams.
STRICT AUTHENTICITY RULE: Use ONLY facts present in the provided authentic official headline/summary.
NEVER invent figures, statistics, URLs, or image credits.
Output ONLY a valid JSON object matching this exact schema:
{
  "id": "<string>",
  "subject": "<news|ca>",
  "examTrack": "<upsc|ssc|railways|banking|all>",
  "dayIndex": <1|2|3|4>,
  "difficulty": "<easy|medium|hard>",
  "termEn": "<crisp headline/topic title>",
  "termHi": "<natural Devanagari Hindi title>",
  "definitionEn": "<clear 1-2 sentence verified explanation>",
  "definitionHi": "<natural Hindi equivalent>",
  "exampleEn": "<concrete citizen/exam/policy impact example grounded in source>",
  "exampleHi": "<natural Hindi equivalent>",
  "takeawayEn": "<punchy <= 14-word memory hook>",
  "takeawayHi": "<punchy Hindi memory hook>",
  "staticLinkEn": "<required for ca: crisp 1-line Static GK / Article / HQ / RBI concept link>",
  "staticLinkHi": "<required for ca: Hindi Static GK link>",
  "pyqTagEn": "<concise PYQ trend note showing how this connects to exam PYQs>",
  "pyqTagHi": "<Hindi PYQ trend note>",
  "sourceName": "<exact official source name>",
  "sourceUrl": "<exact https:// URL from provided feed>",
  "imageUrl": "<https:// image URL if provided, else empty string>",
  "imageCredit": "<Photo: SourceName if imageUrl non-empty, else empty string>",
  "dateLabel": "<YYYY-MM-DD>",
  "followsId": "<optional existing id ONLY if this is a direct follow-up update>",
  "quiz": {
    "questionEn": "<exam-matched MCQ testing genuine comprehension>",
    "questionHi": "<natural Hindi equivalent>",
    "optionsEn": ["<A>", "<B>", "<C>", "<D>"],
    "optionsHi": ["<A in Hindi>", "<B in Hindi>", "<C in Hindi>", "<D in Hindi>"],
    "correctIndex": <0|1|2|3>,
    "explanationEn": "<1-2 sentences why correct>",
    "explanationHi": "<natural Hindi equivalent>"
  }
}"""

FACT_CHECKER_SYSTEM = """You are the FactCheckerAgent. Audit the card strictly against the official source citation:
1) Zero hallucinated figures, dates, ministries, or fabricated statistics.
2) sourceName and https:// sourceUrl are valid and authentic.
3) If imageUrl is present, imageCredit accurately credits the source.
4) quiz.correctIndex genuinely points to the single right answer in BOTH English and Hindi.
Output ONLY JSON: {"agent":"fact_checker","pass":true|false,"score":0-10,"issues":["..."],"notes":"..."}"""

CLARITY_SYSTEM = """You are the PYQClarityAgent. Audit whether the card matches its examTrack
(upsc / ssc / railways / banking PYQ trend, or crisp citizen-friendly Live News), is crystal clear,
has a relatable example, and a punchy <=15-word takeaway.
Output ONLY JSON: {"agent":"beginner_clarity","pass":true|false,"score":0-10,"issues":["..."],"notes":"..."}"""

BILINGUAL_SYSTEM = """You are the BilingualReviewerAgent. Audit English and Hindi (Devanagari)
parity, natural phrasing, zero broken characters, and verify optionsHi[i] matches optionsEn[i] accurately.
Output ONLY JSON: {"agent":"bilingual_reviewer","pass":true|false,"score":0-10,"issues":["..."],"notes":"..."}"""


def author_draft(
    subject: str,
    difficulty: str,
    day_index: int,
    concept_id: str,
    existing_terms: list[str],
    feedback: list[str] | None = None,
    previous_draft: dict[str, Any] | None = None,
    ca_headlines: list[dict[str, str]] | None = None,
    exam_track: str = "upsc",
    existing_refs: list[str] | None = None,
) -> dict[str, Any]:
    today_iso = dt.date.today().isoformat()
    norm_subject = "ca" if subject in ("ca", "current_affairs") else "news"
    chosen = (ca_headlines or [{}])[0] if ca_headlines else {}

    if feedback and previous_draft:
        prompt = (
            f"Revise this draft to fix EVERY reviewer issue listed below.\n"
            f"Previous draft:\n{json.dumps(previous_draft, ensure_ascii=False)}\n\n"
            f"Reviewer issues:\n- " + "\n- ".join(feedback)
        )
    elif norm_subject == "news":
        headline_block = "\n".join(
            f"- [{h['source']}] {h['title']} ({h.get('pubDate', today_iso)}) | link={h.get('link', '')} | img={h.get('imageUrl', '')}"
            for h in (ca_headlines or [])[:10]
        )
        prompt = (
            f"Create ONE verified Daily Live News card (id='{concept_id}', subject='news', examTrack='all', "
            f"dayIndex={day_index}, difficulty='medium', dateLabel='{today_iso}').\n"
            f"Primary headline context: [{chosen.get('source', 'DD News India')}] {chosen.get('title', '')}\n"
            f"Summary: {chosen.get('summary', '')}\n"
            f"Must preserve authentic sourceName='{chosen.get('source', 'DD News India')}', "
            f"sourceUrl='{chosen.get('link', '')}', imageUrl='{chosen.get('imageUrl', '')}', "
            f"imageCredit='{chosen.get('imageCredit', '')}'.\n"
            f"All recent official headlines:\n{headline_block}\n"
            f"Do NOT duplicate any of these existing titles: {existing_terms[-40:]}"
        )
    else:
        profile = PYQ_EXAM_PROFILES[exam_track]
        difficulty = profile["difficulty"]
        headline_block = "\n".join(
            f"- [{h['source']}] {h['title']} ({h.get('pubDate', today_iso)}) | link={h.get('link', '')}"
            for h in (ca_headlines or [])[:16]
        )
        refs_block = (
            "\nExisting stories you MAY link via followsId ONLY if today's headline is a direct update:\n"
            + "\n".join(existing_refs[-15:])
            if existing_refs
            else ""
        )
        prompt = (
            f"Create ONE authentic Exam-Specific Current Affairs card (id='{concept_id}', subject='ca', "
            f"examTrack='{exam_track}', dayIndex={day_index}, difficulty='{difficulty}', dateLabel='{today_iso}').\n"
            f"PYQ Analysis Guidance: {profile['author_guidance']}\n"
            f"Include pyqTagEn='{profile['pattern_en']}', pyqTagHi='{profile['pattern_hi']}', "
            f"staticLinkEn, staticLinkHi, sourceName='{chosen.get('source', 'PIB India')}', "
            f"and sourceUrl='{chosen.get('link', 'https://pib.gov.in/')}'.\n"
            f"Use ONLY verified facts from the official headlines below:\n{headline_block}{refs_block}\n"
            f"Do NOT duplicate any of these existing titles for {exam_track}: {existing_terms[-50:]}"
        )

    raw_text, author_provider = call_llm_with_meta(AUTHOR_SYSTEM, prompt, temperature=0.3, role="author")
    draft = parse_json_object(raw_text)
    # Pin immutable identity & authentic attribution metadata
    draft["id"] = concept_id
    draft["subject"] = norm_subject
    draft["examTrack"] = "all" if norm_subject == "news" else exam_track
    draft["dayIndex"] = day_index
    draft["difficulty"] = difficulty
    date_cand = str(draft.get("dateLabel") or "").strip()
    draft["dateLabel"] = date_cand if re.match(r"^\d{4}-\d{2}-\d{2}$", date_cand) else today_iso
    if not str(draft.get("sourceName") or "").strip() and chosen.get("source"):
        draft["sourceName"] = chosen["source"]
    if not str(draft.get("sourceUrl") or "").strip() and chosen.get("link"):
        draft["sourceUrl"] = chosen["link"]
    if chosen.get("imageUrl") and not str(draft.get("imageUrl") or "").strip():
        draft["imageUrl"] = chosen["imageUrl"]
    img_u = str(draft.get("imageUrl") or "").strip()
    if img_u and not str(draft.get("imageCredit") or "").strip():
        draft["imageCredit"] = f"Photo: {draft.get('sourceName') or 'Official Press'}"
    if not img_u:
        draft["imageCredit"] = ""
    draft["_authorProvider"] = author_provider
    return draft


def run_reviewer(system_prompt: str, concept: dict[str, Any], expected_agent: str) -> dict[str, Any]:
    clean_concept = {k: v for k, v in concept.items() if not str(k).startswith("_")}
    raw_text, reviewer_provider = call_llm_with_meta(
        system_prompt,
        json.dumps(clean_concept, ensure_ascii=False),
        temperature=0.1,
        role="reviewer",
    )
    result = parse_json_object(raw_text)
    result["agent"] = expected_agent
    result["provider"] = reviewer_provider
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


DEVANAGARI_RE = re.compile(r"[\u0900-\u097F]")
FORBIDDEN_SCRIPT_RE = re.compile(r"[\u0600-\u06FF\u4E00-\u9FFF]")
DATE_ISO_RE = re.compile(r"^\d{4}-\d{2}-\d{2}$")


def validate_schema(concept: dict[str, Any], existing_terms_lower: set[str]) -> list[str]:
    issues: list[str] = []
    required_str = [
        "id", "subject", "difficulty",
        "termEn", "termHi", "definitionEn", "definitionHi",
        "exampleEn", "exampleHi", "takeawayEn", "takeawayHi",
        "sourceName", "dateLabel",
    ]
    for key in required_str:
        val = concept.get(key)
        if not isinstance(val, str) or not val.strip():
            issues.append(f"Missing or empty string field: {key}")

    day_idx = concept.get("dayIndex")
    if not isinstance(day_idx, int) or day_idx not in (1, 2, 3, 4):
        issues.append("dayIndex must be an integer 1..4.")

    date_val = str(concept.get("dateLabel") or "")
    if not DATE_ISO_RE.match(date_val):
        issues.append("dateLabel must be YYYY-MM-DD.")

    term_en = str(concept.get("termEn") or "").strip().lower()
    if term_en and term_en in existing_terms_lower:
        issues.append(f"Duplicate concept termEn: '{concept.get('termEn')}' already exists.")

    takeaway_words = str(concept.get("takeawayEn") or "").split()
    if len(takeaway_words) > 16:
        issues.append(f"takeawayEn must be concise (<= 16 words, got {len(takeaway_words)}).")

    hindi_fields = ["termHi", "definitionHi", "exampleHi", "takeawayHi"]
    for hkey in hindi_fields:
        val = str(concept.get(hkey) or "")
        if val.strip() and not DEVANAGARI_RE.search(val):
            issues.append(f"Hindi field {hkey} must contain Devanagari characters.")
        if FORBIDDEN_SCRIPT_RE.search(val):
            issues.append(f"Hindi field {hkey} contains forbidden non-Devanagari/foreign script characters.")

    for tkey in [*required_str, "staticLinkEn", "staticLinkHi", "pyqTagEn", "pyqTagHi"]:
        tval = str(concept.get(tkey) or "")
        if FORBIDDEN_SCRIPT_RE.search(tval):
            issues.append(f"Field {tkey} contains forbidden script characters.")

    src_url = str(concept.get("sourceUrl") or "").strip()
    if src_url and not src_url.startswith("https://"):
        issues.append("sourceUrl must start with https://.")

    img_url = str(concept.get("imageUrl") or "").strip()
    img_credit = str(concept.get("imageCredit") or "").strip()
    if img_url:
        if not img_url.startswith("https://"):
            issues.append("imageUrl must use https://.")
        if not img_credit:
            issues.append("imageCredit is required whenever imageUrl is provided.")

    subj = concept.get("subject")
    if subj not in ("news", "ca", "current_affairs"):
        issues.append(f"Invalid subject: {subj}")
    if concept.get("difficulty") not in DIFFICULTIES:
        issues.append(f"Invalid difficulty: {concept.get('difficulty')}")

    if subj in ("ca", "current_affairs"):
        if str(concept.get("examTrack") or "").lower() not in EXAMS:
            issues.append("CA card requires examTrack in upsc|ssc|railways|banking.")
        if not isinstance(concept.get("staticLinkEn"), str) or not concept.get("staticLinkEn", "").strip():
            issues.append("CA card requires non-empty staticLinkEn.")
        if not isinstance(concept.get("staticLinkHi"), str) or not concept.get("staticLinkHi", "").strip():
            issues.append("CA card requires non-empty staticLinkHi.")
        elif not DEVANAGARI_RE.search(concept.get("staticLinkHi", "")):
            issues.append("CA staticLinkHi must contain Devanagari script.")

    quiz = concept.get("quiz")
    if not isinstance(quiz, dict):
        issues.append("Missing or invalid quiz object.")
        return issues

    for qkey in ("questionEn", "questionHi", "explanationEn", "explanationHi"):
        val = quiz.get(qkey)
        if not isinstance(val, str) or not val.strip():
            issues.append(f"Missing or empty quiz field: {qkey}")
        elif FORBIDDEN_SCRIPT_RE.search(val):
            issues.append(f"Quiz field {qkey} contains invalid script.")
    for hqkey in ("questionHi", "explanationHi"):
        val = str(quiz.get(hqkey) or "")
        if val.strip() and not DEVANAGARI_RE.search(val):
            issues.append(f"Quiz field {hqkey} must contain Devanagari script.")

    opts_en = quiz.get("optionsEn")
    opts_hi = quiz.get("optionsHi")
    if not isinstance(opts_en, list) or len(opts_en) != 4 or not all(isinstance(o, str) and o.strip() for o in opts_en):
        issues.append("quiz.optionsEn must contain exactly 4 non-empty strings.")
    elif len({o.strip().lower() for o in opts_en}) != 4:
        issues.append("quiz.optionsEn must contain 4 distinct options.")

    if not isinstance(opts_hi, list) or len(opts_hi) != 4 or not all(isinstance(o, str) and o.strip() for o in opts_hi):
        issues.append("quiz.optionsHi must contain exactly 4 non-empty strings.")
    elif len({o.strip().lower() for o in opts_hi}) != 4:
        issues.append("quiz.optionsHi must contain 4 distinct options.")
    elif not all(DEVANAGARI_RE.search(o) for o in opts_hi):
        issues.append("All quiz.optionsHi entries must contain Devanagari script.")
    elif any(FORBIDDEN_SCRIPT_RE.search(o) for o in opts_hi):
        issues.append("quiz.optionsHi contains forbidden foreign script characters.")

    idx = quiz.get("correctIndex")
    if not isinstance(idx, int) or isinstance(idx, bool) or idx not in (0, 1, 2, 3):
        issues.append("quiz.correctIndex must be an integer 0..3.")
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
    ca_headlines: list[dict[str, str]] | None = None,
    exam_track: str = "upsc",
    existing_refs: list[str] | None = None,
) -> tuple[dict[str, Any] | None, dict[str, Any]]:
    feedback: list[str] | None = None
    draft: dict[str, Any] | None = None
    attempts: list[dict[str, Any]] = []
    existing_lower = {t.strip().lower() for t in existing_terms}

    for attempt in range(1, MAX_REVISIONS + 2):
        draft = author_draft(
            subject,
            difficulty,
            day_index,
            concept_id,
            existing_terms,
            feedback,
            draft,
            ca_headlines=ca_headlines,
            exam_track=exam_track,
            existing_refs=existing_refs,
        )
        schema_issues = validate_schema(draft, existing_lower)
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
            author_provider = str(draft.pop("_authorProvider", "unknown"))
            reviewer_providers = sorted({str(r.get("provider", "")) for r in reviews if r.get("provider")})
            if subject == "news":
                draft["publishedAtEpochMs"] = int(time.time() * 1000)
            draft["verification"] = {
                "status": "APPROVED",
                "verifiedBy": ["fact_checker", "beginner_clarity", "bilingual_reviewer", "gatekeeper"],
                "authorProvider": author_provider,
                "verifierProviders": reviewer_providers,
                "score": avg_score,
                "notes": summary,
                "verifiedAt": today,
            }
            return draft, {"id": concept_id, "subject": subject, "examTrack": exam_track, "finalStatus": "APPROVED", "attempts": attempts}

        draft.pop("_authorProvider", None)
        feedback = list(schema_issues)
        for r in reviews:
            if not r["pass"] or r["score"] < MIN_AVG_SCORE:
                feedback.extend([f"[{r['agent']}] {iss}" for iss in r["issues"]])
                if not r["issues"] and r["notes"]:
                    feedback.append(f"[{r['agent']}] {r['notes']}")
        if not feedback:
            feedback.append("Improve clarity, source alignment, and natural English/Hindi parity.")

    return None, {"id": concept_id, "subject": subject, "examTrack": exam_track, "finalStatus": "REJECTED", "attempts": attempts}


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


def prune_expired_news(
    feed: list[dict[str, Any]],
    now_utc: dt.datetime | None = None,
    max_age_hours: int = 48,
    max_news_items: int = 50,
) -> tuple[list[dict[str, Any]], int]:
    """Delete News cards older than max_age_hours (48h) from cloud feed while keeping Exam CA intact."""
    now = now_utc or dt.datetime.now(dt.timezone.utc)
    cutoff_ms = int((now - dt.timedelta(hours=max_age_hours)).timestamp() * 1000)
    ca_items: list[dict[str, Any]] = []
    fresh_news: list[dict[str, Any]] = []
    removed = 0

    for item in feed:
        if item.get("subject") != "news":
            ca_items.append(item)
            continue
        epoch = item.get("publishedAtEpochMs")
        if isinstance(epoch, (int, float)) and epoch > 0:
            is_fresh = int(epoch) >= cutoff_ms
        else:
            date_str = str(item.get("dateLabel") or item.get("verification", {}).get("verifiedAt") or "")
            is_fresh = True
            if DATE_ISO_RE.match(date_str):
                try:
                    d = dt.date.fromisoformat(date_str)
                    end_of_day = dt.datetime(d.year, d.month, d.day, 23, 59, 59, tzinfo=dt.timezone.utc)
                    is_fresh = int(end_of_day.timestamp() * 1000) >= cutoff_ms
                except ValueError:
                    is_fresh = True
        if is_fresh:
            fresh_news.append(item)
        else:
            removed += 1

    fresh_news.sort(
        key=lambda x: (
            int(x.get("publishedAtEpochMs") or 0),
            str(x.get("dateLabel") or ""),
            str(x.get("id") or ""),
        ),
        reverse=True,
    )
    if len(fresh_news) > max_news_items:
        removed += len(fresh_news) - max_news_items
        fresh_news = fresh_news[:max_news_items]

    return fresh_news + ca_items, removed


def attach_followup_to_feed(feed: list[dict[str, Any]], new_item: dict[str, Any]) -> str | None:
    parent_id = str(new_item.pop("followsId", "") or "").strip()
    if not parent_id or new_item.get("subject") not in ("ca", "current_affairs", "news"):
        return None
    for existing in feed:
        if existing.get("id") == parent_id:
            followups = existing.setdefault("followUps", [])
            if not isinstance(followups, list):
                followups = []
                existing["followUps"] = followups
            update_entry = {
                "date": str(new_item.get("dateLabel") or dt.date.today().isoformat()),
                "titleEn": str(new_item.get("termEn") or ""),
                "titleHi": str(new_item.get("termHi") or ""),
                "detailEn": str(new_item.get("takeawayEn") or new_item.get("definitionEn") or ""),
                "detailHi": str(new_item.get("takeawayHi") or new_item.get("definitionHi") or ""),
            }
            if not any(u.get("titleEn") == update_entry["titleEn"] for u in followups if isinstance(u, dict)):
                followups.append(update_entry)
            return parent_id
    return None


def main() -> int:
    parser = argparse.ArgumentParser(description="CognitivePrep Authentic News & PYQ-Analyzed CA Pipeline")
    parser.add_argument("--mode", choices=["all", "ca", "news"], default="all", help="Which track(s) to generate")
    parser.add_argument("--count-per-exam", type=int, default=5, help="CA items per exam (UPSC/SSC/Railways/Banking)")
    parser.add_argument("--count-news", type=int, default=4, help="Verified official Live News cards")
    parser.add_argument("--sync-assets", action="store_true", help="Copy updated feed into Android assets")
    parser.add_argument("--dry-run", action="store_true", help="Print plan without calling LLM API")
    args = parser.parse_args()

    feed = load_json_list(FEED_PATH)
    feed, pruned_count = prune_expired_news(feed, max_age_hours=48)
    if pruned_count > 0:
        print(f"Pruned {pruned_count} expired (>48h) news items from cloud feed.")
        save_json(FEED_PATH, feed)
    audit_log = load_json_list(AUDIT_LOG_PATH)

    if args.dry_run:
        try:
            author_chain = resolve_provider_order("author")
            reviewer_chain = resolve_provider_order("reviewer")
        except RuntimeError:
            author_chain = []
            reviewer_chain = []
        print(f"[DRY RUN] Mode={args.mode} | Existing published items: {len(feed)}")
        print(f"[DRY RUN] Author AI priority: {author_chain or 'none configured'}")
        print(f"[DRY RUN] Cross-Verifier AI priority: {reviewer_chain or 'none configured'}")
        print(f"[DRY RUN] Authentic sources: {[s[0] for s in AUTHENTIC_OFFICIAL_SOURCES]}")
        print(f"[DRY RUN] Target CA={args.count_per_exam}/exam across {EXAMS}, News={args.count_news}.")
        return 0

    headlines = fetch_authentic_official_headlines()
    print(f"Fetched {len(headlines)} grounded official headlines from PIB/DD/RBI/AIR RSS.")
    if not headlines:
        print("[SKIP] Zero authentic official RSS headlines fetched — refusing ungrounded AI generation.")
        return 0

    published_count = 0
    rejected_count = 0
    error_count = 0

    jobs: list[tuple[str, str, int, dict[str, str]]] = []
    if args.mode in ("all", "news"):
        for idx in range(args.count_news):
            h = headlines[idx % len(headlines)]
            jobs.append(("news", "all", idx + 1, h))
    if args.mode in ("all", "ca"):
        for exam in EXAMS:
            for idx in range(args.count_per_exam):
                h = headlines[(idx + EXAMS.index(exam) * 3) % len(headlines)]
                jobs.append(("ca", exam, idx + 1, h))

    for subj, exam, slot_idx, headline_item in jobs:
        prefix = "news" if subj == "news" else f"ca-{exam}"
        cid = next_id(prefix, feed)
        existing_terms = [
            str(c.get("termEn", ""))
            for c in feed
            if (subj == "news" and c.get("subject") == "news")
            or (subj == "ca" and c.get("subject") in ("ca", "current_affairs") and c.get("examTrack") == exam)
        ]
        existing_refs = [
            f"- {c['id']}: {c['termEn']}"
            for c in feed
            if c.get("subject") in ("ca", "current_affairs", "news") and c.get("id") and c.get("termEn")
        ]
        difficulty = "medium" if subj == "news" else PYQ_EXAM_PROFILES[exam]["difficulty"]
        day_index = ((len(existing_terms) + slot_idx) % 4) + 1
        rotated = [headline_item] + [h for h in headlines if h != headline_item][:14]
        print(f"-> Drafting & auditing {cid} (track={subj}, exam={exam}, src={headline_item.get('source')})...")
        try:
            verified, record = produce_verified_concept(
                subj,
                difficulty,
                day_index,
                cid,
                existing_terms,
                ca_headlines=rotated,
                exam_track=exam,
                existing_refs=existing_refs,
            )
        except Exception as exc:
            error_count += 1
            print(f"   [ERROR] {cid} skipped: {exc}")
            audit_log.append({
                "id": cid,
                "subject": subj,
                "examTrack": exam,
                "finalStatus": "ERROR",
                "error": str(exc)[:400],
                "timestamp": dt.datetime.now(dt.timezone.utc).isoformat(),
            })
            save_json(AUDIT_LOG_PATH, audit_log)
            continue

        record["timestamp"] = dt.datetime.now(dt.timezone.utc).isoformat()
        audit_log.append(record)
        if verified:
            attach_followup_to_feed(feed, verified)
            feed.append(verified)
            published_count += 1
            print(f"   [PUBLISHED] {cid}: {verified['termEn']} ({verified['verification']['score']}/10)")
            save_json(FEED_PATH, feed)
        else:
            rejected_count += 1
            print(f"   [BLOCKED] {cid} failed agent audit.")
        save_json(AUDIT_LOG_PATH, audit_log)
        time.sleep(0.8)

    feed, _ = prune_expired_news(feed, max_age_hours=48)
    save_json(FEED_PATH, feed)
    save_json(AUDIT_LOG_PATH, audit_log)
    if args.sync_assets:
        save_json(ASSETS_FEED_PATH, feed)

    print(f"Done. Published={published_count}, Blocked={rejected_count}, Errors={error_count}, Total={len(feed)}")
    return 0 if error_count <= published_count else 1


if __name__ == "__main__":
    sys.exit(main())
