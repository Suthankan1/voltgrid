"""Static Mac gate: no premature release/SLSA provenance wiring.

Passes when workflows stay free of id-token OIDC deploy writes and common
release-attestation generators. Does **not** prove org branch protection,
fork-secret admin settings, or signed production releases — those stay OPEN
for the release engineer (see vg-206/08-…).
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

# Patterns that imply a release/provenance pipeline without an ADR on main.
FORBIDDEN_SUBSTRINGS = (
    "id-token: write",
    "slsa-framework/slsa-github-generator",
    "slsa-github-generator",
    "sigstore/cosign-installer",
    "cosign sign",
    "actions/attest-build-provenance",
    "softprops/action-gh-release",
    "ncipollo/release-action",
)


def workflow_files(root: Path) -> list[Path]:
    return sorted((root / ".github" / "workflows").glob("*.yml"))


def check_file(path: Path) -> list[str]:
    text = path.read_text(encoding="utf-8")
    rel = path.as_posix()
    errors: list[str] = []
    lowered = text.lower()
    for needle in FORBIDDEN_SUBSTRINGS:
        if needle.lower() in lowered or needle in text:
            errors.append(f"{rel}: unexpected provenance/release pattern `{needle}`")
    if re.search(r"id-token:\s*write", text):
        errors.append(f"{rel}: `id-token: write` requires a provenance ADR before enablement")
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
        print(f"Release-provenance posture failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(f"Release-provenance static checks passed for {len(files)} workflow file(s).")
    print(
        "Still OPEN (not asserted here): main branch protection / rulesets, "
        "org fork-PR secret isolation UI, signed tags, SLSA deploy attestations, "
        "paid registry / AWS apply provenance."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
