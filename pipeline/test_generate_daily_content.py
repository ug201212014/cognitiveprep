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


if __name__ == "__main__":
    unittest.main()
