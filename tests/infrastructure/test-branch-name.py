"""Exercise the same command used by PR verification and local automation."""

import subprocess
import sys
import unittest
from pathlib import Path


VALIDATOR = Path(__file__).resolve().parents[2] / ".github/scripts/validate-branch-name.py"


class BranchNameTest(unittest.TestCase):
    def check_names(self, names, valid):
        for name in names:
            with self.subTest(name=name):
                command = [sys.executable, str(VALIDATOR), name]
                result = subprocess.run(command, capture_output=True, text=True)
                self.assertEqual(result.returncode == 0, valid, result.stderr)

    def test_existing_branch_conventions(self):
        self.check_names([
            "main", "feat/ops-02-ticket-cursor-pagination",
            "cursor/drv-08-reservations-foundation", "release/v1.2.3",
            "dependabot/npm_and_yarn/apps/operator-web/next-16.2.0",
            "fix/customer's-report", "fix/cost-$5",
        ], True)

    def test_unexpanded_templates(self):
        self.check_names([
            "{branch}", "fix/{branch}", "feat/{{task_id}}", "fix/${BRANCH}",
            "fix/$BRANCH", "fix/<task-id>", "feat/{partial",
        ], False)

    def test_whitespace(self):
        self.check_names([" bad", "bad ", "fix/two words", "fix/a\tb", "fix/a\nb", "fix/a\u00a0b"], False)

    def test_git_invalid_names(self):
        self.check_names([
            "", "HEAD", "-invalid", "feat//bad", "fix/a..b", "fix/x.lock",
            "fix/trailing/", "fix/origin~1", "fix/a:b",
        ], False)


if __name__ == "__main__":
    unittest.main()
