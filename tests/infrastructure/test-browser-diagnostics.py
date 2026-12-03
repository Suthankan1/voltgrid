import json
import os
import subprocess
import tempfile
import unittest
from pathlib import Path


SCRIPT = Path(__file__).resolve().parents[2] / ".github/scripts/summarize-browser-tests.sh"


class BrowserDiagnosticsTests(unittest.TestCase):
    def test_keeps_counts_and_run_metadata_only(self):
        report = {
            "stats": {"expected": 12, "unexpected": 1, "flaky": 2, "skipped": 3},
            "errors": [{"message": "synthetic bearer token"}],
            "suites": [{"attachments": [{"path": "test-results/operator-auth.json"}]}],
        }
        evidence, summary = self.summarize(report, "failure")
        self.assertEqual(evidence, {
            "sha": "a" * 40, "run_id": "123", "attempt": 2, "job": "operator-chromium-1",
            "result": "failure", "browser_result": "failure",
            "counts": {"passed": 12, "failed": 1, "flaky": 2, "skipped": 3},
        })
        self.assertIn(json.dumps(evidence, indent=2), summary)
        self.assertNotIn("synthetic bearer token", summary)
        self.assertNotIn("operator-auth.json", summary)

    def test_missing_report_preserves_failure_and_unknown_counts(self):
        evidence, _ = self.summarize(None, "skipped")
        self.assertEqual(evidence["result"], "failure")
        self.assertEqual(evidence["browser_result"], "skipped")
        self.assertIsNone(evidence["counts"])

    def summarize(self, report, browser_result):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            raw = root / "raw.json"
            if report is not None:
                raw.write_text(json.dumps(report), encoding="utf-8")
            output = root / "browser.json"
            summary = root / "summary"
            subprocess.run(
                ["bash", str(SCRIPT), str(raw), str(output)],
                env={
                    **os.environ, "GITHUB_SHA": "a" * 40, "GITHUB_RUN_ID": "123",
                    "GITHUB_RUN_ATTEMPT": "2", "DIAGNOSTIC_JOB": "operator-chromium-1",
                    "JOB_RESULT": "failure", "BROWSER_RESULT": browser_result,
                    "GITHUB_STEP_SUMMARY": str(summary),
                },
                check=True,
            )
            return json.loads(output.read_text()), summary.read_text()


if __name__ == "__main__":
    unittest.main()
