# CognitivePrep — Automated Multi-Agent AI Content Pipeline

Har concept aur quiz question **publish hone se pehle 5-role Agent Council** se check hota hai:

1. **AuthorAgent** — Drafts bilingual (English + Hindi) definition, real-life example, takeaway, and MCQ.
2. **FactCheckerAgent** — Verifies factual accuracy and correct answer index.
3. **BeginnerClarityAgent** — Ensures zero-background clarity and right difficulty (`easy`/`medium`/`hard`).
4. **BilingualReviewerAgent** — Audits natural English & Hindi (Devanagari) parity.
5. **GatekeeperAgent** — Publishes to `content/feed.json` **ONLY** if ALL reviewers pass (`score >= 8.0`). Failed items auto-revise (up to 2 retries) or are blocked and logged in `content/audit_log.json`.

## Free AI Providers Supported
Set **any ONE** of these free API keys as an environment variable (or GitHub Actions Secret):
- `GEMINI_API_KEY` — Google AI Studio free tier (`gemini-2.5-flash`)
- `GROQ_API_KEY` — Groq free tier (`llama-3.3-70b-versatile`)
- `OPENROUTER_API_KEY` — OpenRouter free models (`google/gemma-3-27b-it:free`)

## Run Locally
```bash
python3 pipeline/generate_daily_content.py --dry-run
GEMINI_API_KEY="your_key" python3 pipeline/generate_daily_content.py --count-per-subject 2 --sync-assets
```

## Automated Daily Run (GitHub Actions)
Push this repo to GitHub and add `GEMINI_API_KEY` (or `GROQ_API_KEY` / `OPENROUTER_API_KEY`) under **Settings → Secrets → Actions**.
`.github/workflows/daily_ai_content.yml` runs automatically every day at **05:30 AM IST**.
Then paste your raw `content/feed.json` URL in **CognitivePrep → Settings → Remote Feed URL** for automatic daily sync inside the Android app!
