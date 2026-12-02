"""Validate a short branch name before creating a branch or accepting a PR.

Automation can use the prospective branch name directly:
    python3 .github/scripts/validate-branch-name.py "$branch" && git switch -c "$branch"
"""

import re
import subprocess
import sys


def main(arguments: list[str]) -> None:
    if len(arguments) != 1:
        sys.exit("Usage: python3 .github/scripts/validate-branch-name.py BRANCH")

    branch = arguments[0]
    if any(character.isspace() for character in branch):
        sys.exit("Branch names must not contain whitespace.")
    if re.search(r"[{}]|<[^<>]+>|\$[A-Za-z_][A-Za-z_0-9]*", branch):
        sys.exit("Replace template placeholders in the branch name before continuing.")

    result = subprocess.run(
        ["git", "check-ref-format", "--branch", branch],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )
    if result.returncode:
        sys.exit("The branch name failed git check-ref-format --branch.")


if __name__ == "__main__":
    main(sys.argv[1:])
