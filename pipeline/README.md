# CognitivePrep — Automated Multi-Agent AI Content Pipeline

Har concept aur quiz question **publish hone se pehle 5-role Agent Council** se check hota hai:

1. **AuthorAgent** — Drafts bilingual (English + Hindi) definition, real-life example, takeaway, and MCQ.
2. **FactCheckerAgent** — Verifies factual accuracy and correct answer index.
3. **BeginnerClarityAgent** — Ensures zero-background clarity and right difficulty (`easy`/`medium`/`hard`).
4. **BilingualReviewerAgent** — Audits natural English & Hindi (Devanagari) parity.
5. **GatekeeperAgent** — Publishes to `content/feed.json` **ONLY** if ALL reviewers pass (`score >= 8.0`). Failed items auto-revise (up to 2 retries) or are blocked and logged in `content/audit_log.json`.

## Free AI Providers & Dual-AI Cross-Verification
Set **one or BOTH** of these free API keys as environment variables (or GitHub Actions Secrets):
- `GEMINI_API_KEY` — Google AI Studio free tier (`gemini-3.5-flash-lite`)
- `GROQ_API_KEY` — Groq free tier (`openai/gpt-oss-120b`, fallback `openai/gpt-oss-20b` / `qwen/qwen3.8-27b`)
- `OPENROUTER_API_KEY` — OpenRouter free models (`google/gemma-3-27b-it:free`)

> **Recommended (₹0 Dual-AI Setup):** Add **both** `GEMINI_API_KEY` and `GROQ_API_KEY` in GitHub Secrets.
> `AuthorAgent` drafts on **Gemini**, and `FactCheckerAgent`, `BeginnerClarityAgent`, and `BilingualReviewerAgent` independently cross-verify on **Groq**!

## Run Locally
```bash
python3 pipeline/generate_daily_content.py --dry-run
GEMINI_API_KEY="your_key" GROQ_API_KEY="your_groq_key" python3 pipeline/generate_daily_content.py --count-per-subject 2 --sync-assets
```

## Automated Daily Run (GitHub Actions)
Push this repo to GitHub and add `GEMINI_API_KEY` and `GROQ_API_KEY` under **Settings → Secrets → Actions**.
`.github/workflows/daily_ai_content.yml` runs automatically 6 times a day (20/subject/day) and cross-verifies every card before publishing.
Then paste your raw `content/feed.json` URL in **CognitivePrep → Settings → Remote Feed URL** for automatic daily sync inside the Android app!
