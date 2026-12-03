"""Static Mac gate: workflow YAML must not weaken fork PR isolation.

Fails when workflows introduce pull_request_target, workflow_run chains,
repository secrets beyond GITHUB_TOKEN, or missing contents:read permissions.
Does not prove org/repo fork-secret policy or SLSA release provenance.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

ALLOWED_SECRET_REFS = {"secrets.GITHUB_TOKEN"}
DANGEROUS_TRIGGERS = ("pull_request_target", "workflow_run:")
WRITE_PERM_ALLOWLIST = {"security-events"}


def workflow_files(root: Path) -> list[Path]:
    return sorted((root / ".github" / "workflows").glob("*.yml"))


def check_file(path: Path) -> list[str]:
    text = path.read_text(encoding="utf-8")
    rel = path.as_posix()
    errors: list[str] = []

    for trigger in DANGEROUS_TRIGGERS:
        if trigger in text:
            errors.append(f"{rel}: forbidden trigger/pattern `{trigger}`")

    for match in re.finditer(r"secrets\.[A-Za-z0-9_]+", text):
        ref = match.group(0)
        if ref not in ALLOWED_SECRET_REFS:
            errors.append(f"{rel}: disallowed secret reference `{ref}`")

    if "permissions:" not in text:
        errors.append(f"{rel}: missing explicit `permissions:` block")
    elif not re.search(r"contents:\s*read", text):
        errors.append(f"{rel}: expected `contents: read` somewhere in permissions")

    if re.search(r"^[ \t]*permissions:[ \t]*write-all(?:[ \t]*#.*)?[ \t]*$", text, re.M):
        errors.append(f"{rel}: broad `permissions: write-all` is not allowed")

    for match in re.finditer(r"^[ \t]*([A-Za-z0-9_-]+):[ \t]*write(?:[ \t]*#.*)?[ \t]*$", text, re.M):
        perm = match.group(1)
        if perm not in WRITE_PERM_ALLOWLIST:
            errors.append(f"{rel}: unexpected write permission `{perm}: write`")

    if "id-token:" in text and re.search(r"id-token:\s*write", text):
        errors.append(f"{rel}: `id-token: write` not allowed without provenance ADR")

    return errors


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    files = workflow_files(root)
    if not files:
        print("No workflow YAML under .github/workflows", file=sys.stderr)
        return 1

    errors: list[str] = []
    for path in files:
        errors.extend(check_file(path))

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"Fork-isolation policy failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(f"Fork-isolation static checks passed for {len(files)} workflow file(s).")
    print("Still not claimed: org fork-secret settings, signed releases, SLSA provenance.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
