"""Mac gate: ACM ALB wiring present; no false MSK resources claimed in Terraform."""
from __future__ import annotations

import re
import sys
from pathlib import Path

MSK_RESOURCE_RE = re.compile(r'^\s*resource\s+"aws_msk[a-z0-9_]*"', re.M)


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    tf_root = root / "infrastructure" / "terraform"
    errors: list[str] = []

    if not tf_root.is_dir():
        print("missing infrastructure/terraform", file=sys.stderr)
        return 1

    tf_files = list(tf_root.rglob("*.tf"))
    joined = "\n".join(p.read_text(encoding="utf-8") for p in tf_files)

    if 'variable "acm_certificate_arn"' not in joined:
        errors.append("terraform: missing variable acm_certificate_arn")
    if "certificate_arn" not in joined or "var.acm_certificate_arn" not in joined:
        errors.append("terraform: HTTPS listener must reference var.acm_certificate_arn")

    for path in tf_files:
        text = path.read_text(encoding="utf-8")
        for match in MSK_RESOURCE_RE.finditer(text):
            errors.append(f"{path.relative_to(root)}: unexpected MSK resource `{match.group(0).strip()}`")

    dossier = root / "docs" / "audit" / "verification" / "vg-203" / "08-acm-msk-cutover-posture.md"
    if not dossier.is_file():
        errors.append("missing vg-203/08-acm-msk-cutover-posture.md")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-203 ACM/MSK posture failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(f"ACM ALB ARN wiring present; no aws_msk_* resources in {len(tf_files)} Terraform files.")
    print("Still not claimed: ACM issuance, MSK provision, live WSS cloud acceptance.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
