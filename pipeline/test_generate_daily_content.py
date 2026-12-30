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

    def test_produce_verified_concept_records_dual_ai_providers(self):
        draft_payload = {
            "id": "pol-999",
            "subject": "political_science",
            "dayIndex": 1,
            "difficulty": "easy",
            "termEn": "Judicial Review",
            "termHi": "न्यायिक समीक्षा",
            "definitionEn": "Courts can examine whether laws follow the Constitution.",
            "definitionHi": "न्यायालय जांच सकते हैं कि कानून संविधान के अनुसार हैं या नहीं।",
            "exampleEn": "Supreme Court striking down an unconstitutional provision.",
            "exampleHi": "सर्वोच्च न्यायालय द्वारा असंवैधानिक प्रावधान को रद्द करना।",
            "takeawayEn": "Courts guard constitutional limits.",
            "takeawayHi": "अदालतें संविधान की सीमा की रक्षा करती हैं।",
            "quiz": {
                "questionEn": "What is Judicial Review?",
                "questionHi": "न्यायिक समीक्षा क्या है?",
                "optionsEn": ["A", "B", "C", "D"],
                "optionsHi": ["क", "ख", "ग", "घ"],
                "correctIndex": 0,
                "explanationEn": "Option A defines judicial review.",
                "explanationHi": "विकल्प क न्यायिक समीक्षा को परिभाषित करता है।",
            },
        }
        review_payload = {"pass": True, "score": 9.3, "issues": [], "notes": "Accurate"}

        def fake_call(system_prompt, user_prompt, temperature=0.3, role="author"):
            if role == "author":
                return json.dumps(draft_payload), "gemini:gemini-3.5-flash-lite"
            return json.dumps(review_payload), "groq:openai/gpt-oss-120b"

        with mock.patch.object(gdc, "call_llm_with_meta", side_effect=fake_call):
            verified, audit = gdc.produce_verified_concept(
                subject="political_science",
                difficulty="easy",
                day_index=1,
                concept_id="pol-999",
                existing_terms=[],
            )

        self.assertIsNotNone(verified)
        self.assertEqual(audit["finalStatus"], "APPROVED")
        self.assertEqual(verified["verification"]["authorProvider"], "gemini:gemini-3.5-flash-lite")
        self.assertEqual(verified["verification"]["verifierProviders"], ["groq:openai/gpt-oss-120b"])

    def test_parse_rss_headlines_and_current_affairs_schema(self):
        rss = """<?xml version="1.0" encoding="UTF-8"?>
        <rss><channel>
          <item><title>RBI releases digital payment fraud framework</title><pubDate>Tue, 30 Dec 2026</pubDate></item>
          <item><title>DRDO transfers NASM-SR technology</title><pubDate>Tue, 30 Dec 2026</pubDate></item>
        </channel></rss>"""
        parsed = gdc.parse_rss_headlines(rss, "PIB India")
        self.assertEqual(len(parsed), 2)
        self.assertEqual(parsed[0]["source"], "PIB India")

        ca_draft = {
            "id": "ca-001",
            "subject": "current_affairs",
            "dayIndex": 1,
            "difficulty": "easy",
            "termEn": "RBI Fraud Compensation",
            "termHi": "आरबीआई डिजिटल धोखाधड़ी मुआवज़ा",
            "definitionEn": "Up to 85% compensation capped at Rs 25,000 for eligible digital frauds.",
            "definitionHi": "पात्र डिजिटल धोखाधड़ी में ₹25,000 तक 85% मुआवज़ा प्रस्तावित।",
            "exampleEn": "UPI fraud victims reporting promptly qualify under the proposed rule.",
            "exampleHi": "समय पर रिपोर्ट करने वाले यूपीआई पीड़ित पात्र होंगे।",
            "takeawayEn": "85% cover up to Rs 25k builds digital trust.",
            "takeawayHi": "₹25,000 तक 85% सुरक्षा डिजिटल विश्वास बढ़ाती है।",
            "quiz": {
                "questionEn": "What is the proposed cap?",
                "questionHi": "प्रस्तावित सीमा क्या है?",
                "optionsEn": ["Rs 25,000", "Rs 50,000", "Rs 1,00,000", "Rs 10,000"],
                "optionsHi": ["₹25,000 सीमा", "₹50,000 सीमा", "₹1,00,000 सीमा", "₹10,000 सीमा"],
                "correctIndex": 0,
                "explanationEn": "The framework proposes 85% up to Rs 25,000.",
                "explanationHi": "फ्रेमवर्क में 85% या ₹25,000 तक सीमा है।",
            },
        }
        # Missing staticLinkEn / staticLinkHi must be flagged
        issues = gdc.validate_schema(ca_draft, set())
        self.assertTrue(any("staticLinkEn" in i for i in issues))
        ca_draft["staticLinkEn"] = "RBI established 1935 under RBI Act 1934."
        ca_draft["staticLinkHi"] = "आरबीआई की स्थापना 1935 में आरबीआई अधिनियम 1934 के तहत हुई।"
        self.assertEqual(gdc.validate_schema(ca_draft, set()), [])

        # Malformed RSS XML returns [] cleanly without crashing
        self.assertEqual(gdc.parse_rss_headlines("<html>blocked</html>", "PIB"), [])

        # Non-Devanagari or forbidden exam tags fail schema deterministically
        bad_draft = dict(ca_draft)
        bad_draft["staticLinkEn"] = "UPSC exam fact."
        self.assertTrue(any("exam labels" in i for i in gdc.validate_schema(bad_draft, set())))

    def test_attach_followup_to_feed_updates_parent_card(self):
        feed = [{"id": "ca-001", "subject": "current_affairs", "termEn": "RBI Digital Fraud Rule"}]
        child = {
            "id": "ca-015",
            "subject": "current_affairs",
            "dateLabel": "2026-12-30",
            "followsId": "ca-001",
            "termEn": "RBI Launches Fraud Portal",
            "termHi": "आरबीआई ने फ्रॉड पोर्टल शुरू किया",
            "takeawayEn": "Banks must settle eligible claims within 30 days.",
            "takeawayHi": "बैंकों को 30 दिनों के भीतर पात्र दावे निपटाने होंगे।",
        }
        linked = gdc.attach_followup_to_feed(feed, child)
        self.assertEqual(linked, "ca-001")
        self.assertNotIn("followsId", child)
        self.assertEqual(len(feed[0]["followUps"]), 1)
        self.assertEqual(feed[0]["followUps"][0]["date"], "2026-12-30")


if __name__ == "__main__":
    unittest.main()
