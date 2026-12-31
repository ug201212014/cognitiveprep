import json
import os
import sys
import unittest
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parent))
import generate_daily_content as gdc  # noqa: E402


class TestGroqDualAiPipeline(unittest.TestCase):
    def test_dual_ai_routing_prefers_gemini_author_and_groq_reviewer(self):
        with mock.patch.dict(
            os.environ,
            {"GEMINI_API_KEY": "gem-test", "GROQ_API_KEY": "groq-test"},
            clear=True,
        ):
            self.assertEqual(gdc.resolve_provider_order("author"), ["gemini", "groq"])
            self.assertEqual(gdc.resolve_provider_order("reviewer"), ["groq", "gemini"])

    def test_single_groq_key_serves_both_author_and_reviewer(self):
        with mock.patch.dict(os.environ, {"GROQ_API_KEY": "groq-test"}, clear=True):
            self.assertEqual(gdc.resolve_provider_order("author"), ["groq"])
            self.assertEqual(gdc.resolve_provider_order("reviewer"), ["groq"])

    def test_groq_model_fallback_recovers_on_400_response_format_and_deprecated_model(self):
        calls = []

        def fake_openai_compat(url, api_key, model, system_prompt, user_prompt, temperature, use_json_format=True):
            calls.append((model, use_json_format))
            if model == "openai/gpt-oss-120b" and use_json_format:
                raise RuntimeError("LLM API HTTP 400: response_format json_object not supported")
            if model == "openai/gpt-oss-120b" and not use_json_format:
                raise RuntimeError("LLM API HTTP 404: model retired")
            return '{"agent": "fact_checker", "pass": true, "score": 9.4, "issues": [], "notes": "ok"}'

        with mock.patch.dict(os.environ, {"GROQ_API_KEY": "groq-test"}, clear=True):
            with mock.patch.object(gdc, "_call_openai_compat", side_effect=fake_openai_compat):
                text, provider = gdc._call_groq("sys", "usr", 0.1)

        self.assertEqual(provider, "groq:openai/gpt-oss-20b")
        self.assertIn("fact_checker", text)
        self.assertEqual(
            calls,
            [
                ("openai/gpt-oss-120b", True),
                ("openai/gpt-oss-120b", False),
                ("openai/gpt-oss-20b", True),
            ],
        )

    def test_reviewer_falls_back_from_groq_to_gemini_on_error(self):
        with mock.patch.dict(
            os.environ,
            {"GEMINI_API_KEY": "gem-test", "GROQ_API_KEY": "groq-test"},
            clear=True,
        ):
            with mock.patch.object(gdc, "_call_groq", side_effect=RuntimeError("429 rate limit")):
                with mock.patch.object(gdc, "_call_gemini", return_value='{"pass": true}'):
                    text, provider = gdc.call_llm_with_meta("sys", "usr", 0.1, role="reviewer")

        self.assertEqual(text, '{"pass": true}')
        self.assertTrue(provider.startswith("gemini:"))

    def test_parse_json_object_handles_think_tags_and_fences(self):
        raw = "<think>reasoning step</think>\n```json\n{\"pass\": true, \"score\": 9.1}\n```"
        parsed = gdc.parse_json_object(raw)
        self.assertTrue(parsed["pass"])
        self.assertEqual(parsed["score"], 9.1)

    def test_produce_verified_pyq_ca_records_dual_ai_providers(self):
        draft_payload = {
            "id": "ca-upsc-099",
            "subject": "ca",
            "examTrack": "upsc",
            "dayIndex": 1,
            "difficulty": "hard",
            "termEn": "Finance Commission 16th Terms",
            "termHi": "16वाँ वित्त आयोग कार्यक्षेत्र",
            "definitionEn": "The Finance Commission recommends Centre-State vertical and horizontal tax devolution.",
            "definitionHi": "वित्त आयोग केंद्र और राज्यों के बीच कर बंटवारे की सिफारिश करता है।",
            "exampleEn": "Article 280 guides five-year fiscal grants.",
            "exampleHi": "अनुच्छेद 280 पांच-वर्षीय राजकोषीय अनुदान का मार्गदर्शन करता है।",
            "takeawayEn": "Article 280 mandates tax devolution.",
            "takeawayHi": "अनुच्छेद 280 कर बंटवारे को निर्देशित करता है।",
            "staticLinkEn": "Article 280 of Indian Constitution",
            "staticLinkHi": "भारतीय संविधान का अनुच्छेद 280",
            "pyqTagEn": "UPSC PYQ Pattern: Constitutional Bodies",
            "pyqTagHi": "UPSC PYQ पैटर्न: संवैधानिक निकाय",
            "sourceName": "PIB India",
            "sourceUrl": "https://pib.gov.in/",
            "dateLabel": "2026-12-31",
            "quiz": {
                "questionEn": "Which Article provides for the Finance Commission?",
                "questionHi": "वित्त आयोग का प्रावधान किस अनुच्छेद में है?",
                "optionsEn": ["Article 280", "Article 324", "Article 148", "Article 356"],
                "optionsHi": ["अनुच्छेद 280", "अनुच्छेद 324", "अनुच्छेद 148", "अनुच्छेद 356"],
                "correctIndex": 0,
                "explanationEn": "Article 280 constitutes the Finance Commission.",
                "explanationHi": "अनुच्छेद 280 वित्त आयोग का गठन करता है।",
            },
        }
        review_payload = {"pass": True, "score": 9.3, "issues": [], "notes": "Accurate"}

        def fake_call(system_prompt, user_prompt, temperature=0.3, role="author"):
            if role == "author":
                return json.dumps(draft_payload), "gemini:gemini-3.5-flash-lite"
            return json.dumps(review_payload), "groq:openai/gpt-oss-120b"

        with mock.patch.object(gdc, "call_llm_with_meta", side_effect=fake_call):
            verified, audit = gdc.produce_verified_concept(
                subject="ca",
                difficulty="hard",
                day_index=1,
                concept_id="ca-upsc-099",
                existing_terms=[],
                ca_headlines=[{"source": "PIB India", "title": "16th Finance Commission update", "link": "https://pib.gov.in/1"}],
                exam_track="upsc",
            )

        self.assertIsNotNone(verified)
        self.assertEqual(audit["finalStatus"], "APPROVED")
        self.assertEqual(verified["examTrack"], "upsc")
        self.assertEqual(verified["verification"]["authorProvider"], "gemini:gemini-3.5-flash-lite")
        self.assertEqual(verified["verification"]["verifierProviders"], ["groq:openai/gpt-oss-120b"])

    def test_parse_rss_extracts_real_photo_and_credit(self):
        rss = """<?xml version="1.0" encoding="UTF-8"?>
        <rss xmlns:media="http://search.yahoo.com/mrss/"><channel>
          <item>
            <title>Cabinet approves green corridor infrastructure</title>
            <link>https://ddnews.gov.in/en/green-corridor</link>
            <pubDate>Thu, 31 Dec 2026 08:00:00 +0530</pubDate>
            <media:content url="https://ddnews.gov.in/wp-content/uploads/2026/12/corridor.jpg" type="image/jpeg"/>
          </item>
        </channel></rss>"""
        parsed = gdc.parse_rss_headlines(rss, "DD News India")
        self.assertEqual(len(parsed), 1)
        self.assertEqual(parsed[0]["source"], "DD News India")
        self.assertEqual(parsed[0]["imageUrl"], "https://ddnews.gov.in/wp-content/uploads/2026/12/corridor.jpg")
        self.assertEqual(parsed[0]["imageCredit"], "Photo: DD News India")

    def test_image_url_requires_image_credit_in_schema(self):
        news_item = {
            "id": "news-001",
            "subject": "news",
            "examTrack": "all",
            "dayIndex": 1,
            "difficulty": "medium",
            "termEn": "New Rail Link Opens",
            "termHi": "नया रेल लिंक शुरू",
            "definitionEn": "A new high-speed link connects ports.",
            "definitionHi": "एक नया रेल लिंक बंदरगाहों को जोड़ता है।",
            "exampleEn": "Cargo movement speeds up.",
            "exampleHi": "माल ढुलाई तेज़ होती है।",
            "takeawayEn": "New rail link speeds freight.",
            "takeawayHi": "नया रेल लिंक माल ढुलाई तेज़ करता है।",
            "sourceName": "DD News India",
            "sourceUrl": "https://ddnews.gov.in/en/rail",
            "imageUrl": "https://ddnews.gov.in/photo.jpg",
            "imageCredit": "",
            "dateLabel": "2026-12-31",
            "quiz": {
                "questionEn": "Which sector benefits?",
                "questionHi": "किस क्षेत्र को लाभ होगा?",
                "optionsEn": ["रेल", "सड़क", "हवा", "पानी"],
                "optionsHi": ["रेल माल ढुलाई", "खेल", "सिनेमा", "बागवानी"],
                "correctIndex": 0,
                "explanationEn": "Rail freight speeds up.",
                "explanationHi": "रेल माल ढुलाई तेज़ होती है।",
            },
        }
        issues = gdc.validate_schema(news_item, set())
        self.assertTrue(any("imageCredit" in i for i in issues))

    def test_attach_followup_to_feed_updates_parent_story(self):
        parent = {"id": "news-001", "subject": "news", "termEn": "Original Story", "followUps": []}
        child = {
            "id": "news-002",
            "subject": "news",
            "dateLabel": "2026-12-31",
            "termEn": "Latest Progress",
            "termHi": "ताज़ा प्रगति",
            "takeawayEn": "Phase 1 approved.",
            "takeawayHi": "पहला चरण मंज़ूर।",
            "followsId": "news-001",
        }
        linked = gdc.attach_followup_to_feed([parent], child)
        self.assertEqual(linked, "news-001")
        self.assertEqual(len(parent["followUps"]), 1)

    def test_prune_expired_news_removes_old_news_but_keeps_ca_and_fresh_news(self):
        import datetime as dt
        now = dt.datetime(2026, 12, 31, 18, 0, tzinfo=dt.timezone.utc)
        old_ms = int((now - dt.timedelta(hours=52)).timestamp() * 1000)
        fresh_ms = int((now - dt.timedelta(hours=6)).timestamp() * 1000)
        feed = [
            {"id": "news-old", "subject": "news", "dateLabel": "2026-12-28", "publishedAtEpochMs": old_ms},
            {"id": "news-fresh", "subject": "news", "dateLabel": "2026-12-31", "publishedAtEpochMs": fresh_ms},
            {"id": "ca-upsc-001", "subject": "ca", "examTrack": "upsc", "dateLabel": "2026-12-25"},
        ]
        pruned, count = gdc.prune_expired_news(feed, now_utc=now, max_age_hours=48)
        ids = {c["id"] for c in pruned}
        self.assertEqual(count, 1)
        self.assertNotIn("news-old", ids)
        self.assertIn("news-fresh", ids)
        self.assertIn("ca-upsc-001", ids)


if __name__ == "__main__":
    unittest.main()
