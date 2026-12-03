import json
import subprocess
import tempfile
import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
SCOPE = ROOT / ".github/scripts/release-pr-scope.py"
GATE = ROOT / ".github/scripts/verify-release-result.jq"
REQUIRED = ("security", "codeql")
OPTIONAL = (
    "authorization", "authorization-flow", "browser-sessions", "driver", "identity", "image-scan",
    "observability", "operations", "operator", "restore", "station", "telemetry", "terraform",
)


class ReleaseScopeTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.repo = Path(temp.name)
        self.git("init", "-q")
        self.git("config", "user.name", "Fixture")
        self.git("config", "user.email", "fixture@example.invalid")
        self.write("apps/operator-web/component", "code")
        self.git("add", "-A")
        self.git("commit", "-qm", "baseline")

    def git(self, *args):
        subprocess.run(["git", *args], cwd=self.repo, check=True, capture_output=True)

    def write(self, relative, content):
        path = self.repo / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content)

    def classify_changes(self):
        self.git("add", "-A")
        self.git("commit", "--allow-empty", "-qm", "candidate")
        result = subprocess.run(
            ["python3", str(SCOPE), "HEAD^", "HEAD"],
            cwd=self.repo,
            check=True,
            capture_output=True,
            text=True,
        )
        return result.stdout.strip()

    def test_documentation_and_tracker_paths_are_lightweight(self):
        self.write("docs/development/notes with spaces.md", "docs")
        self.write("docs/development/tasks.csv", "docs")
        self.assertEqual(self.classify_changes(), "documentation")

    def test_mixed_changes_and_executable_docs_are_full(self):
        self.write("docs/dev.md", "docs")
        self.write("apps/operator-web/component", "updated")
        self.assertEqual(self.classify_changes(), "full")
        self.write("docs/development/validate.py", "code")
        self.assertEqual(self.classify_changes(), "full")

    def test_rename_from_product_code_to_docs_is_full(self):
        (self.repo / "docs").mkdir()
        self.git("mv", "apps/operator-web/component", "docs/new.md")
        self.assertEqual(self.classify_changes(), "full")

    def test_empty_diff_is_full(self):
        self.assertEqual(self.classify_changes(), "full")


class ReleaseResultTests(unittest.TestCase):
    def report(self, mode):
        optional = "success" if mode == "full" else "skipped"
        return {
            "mode": mode,
            "scope_result": "success",
            "suites": {
                **dict.fromkeys(REQUIRED, "success"),
                **dict.fromkeys(OPTIONAL, optional),
            },
        }

    def evaluate(self, report):
        return subprocess.run(
            ["jq", "-e", "-f", str(GATE)],
            input=json.dumps(report),
            text=True,
            capture_output=True,
            check=False,
        )

    def assert_result(self, report, passes):
        result = self.evaluate(report)
        self.assertEqual(result.returncode, 0 if passes else 1, result.stderr)
        self.assertEqual(result.stdout.strip(), "true" if passes else "false")

    def test_full_and_documentation_success(self):
        for mode in ("full", "documentation"):
            with self.subTest(mode=mode):
                self.assert_result(self.report(mode), True)

    def test_every_full_suite_must_succeed(self):
        for suite in (*REQUIRED, *OPTIONAL):
            for status in ("failure", "cancelled", "skipped"):
                with self.subTest(suite=suite, status=status):
                    report = self.report("full")
                    report["suites"][suite] = status
                    self.assert_result(report, False)

    def test_documentation_does_not_mask_security_or_other_failures(self):
        for suite, status in (("security", "failure"), ("codeql", "cancelled"), ("station", "failure")):
            with self.subTest(suite=suite, status=status):
                report = self.report("documentation")
                report["suites"][suite] = status
                self.assert_result(report, False)

    def test_missing_or_unknown_scope_and_missing_suite_fail(self):
        report = self.report("")
        self.assert_result(report, False)
        report = self.report("full")
        report["scope_result"] = "failure"
        self.assert_result(report, False)
        report = self.report("full")
        del report["suites"]["identity"]
        self.assert_result(report, False)


if __name__ == "__main__":
    unittest.main()
