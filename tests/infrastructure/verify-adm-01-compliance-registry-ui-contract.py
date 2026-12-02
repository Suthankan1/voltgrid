"""Mac gate: ADM-01 operator compliance UI stays counsel-unverified; activation withheld."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "apps/operator-web/src/lib/compliance-registry-policy.ts": [
        'CounselVerificationMode = "UNVERIFIED_BY_DEFAULT"',
        "interpretComplianceRegistryStatus",
        "mayAllowCommercialActivationByDefault",
    ],
    "apps/operator-web/src/lib/compliance-registry-api.ts": [
        "getComplianceRegistrySnapshot",
        "complianceRegistryStatus",
        "complianceAuthorityRecords",
        "evaluateCommercialActivation",
    ],
    "apps/operator-web/src/lib/compliance-registry-model.ts": [
        "buildComplianceRegistryModel",
        "activationAllowed: false",
    ],
    "apps/operator-web/src/app/(operator)/compliance/page.tsx": [
        "getComplianceRegistrySnapshot",
        "ComplianceRegistryView",
    ],
    "apps/operator-web/src/components/compliance/compliance-registry-view.tsx": [
        "ComplianceRegistryView",
        "UNVERIFIED_BY_DEFAULT",
    ],
    "apps/operator-web/tests/compliance-registry-policy.test.mjs": [
        "gate interpretation refuses verified/allowed echoes",
    ],
    "apps/operator-web/tests/compliance-registry-model.test.mjs": [
        "live records ignore counsel-verified and activation-allowed echoes",
    ],
    "apps/operator-web/tests/compliance-registry-components.test.mjs": [
        "ComplianceRegistryView renders records with counsel unverified banner",
    ],
    "docs/audit/verification/adm-01/05-operator-compliance-registry-ui.md": [
        "complianceRegistryStatus",
        "complianceAuthorityRecords",
        "UNVERIFIED_BY_DEFAULT",
    ],
}


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    errors: list[str] = []

    for rel, snippets in REQUIRED.items():
        path = root / rel
        if not path.is_file():
            errors.append(f"missing file: {rel}")
            continue
        text = path.read_text(encoding="utf-8")
        for snippet in snippets:
            if snippet not in text:
                errors.append(f"{rel}: missing `{snippet}`")

    readme = (root / "docs/audit/verification/adm-01/README.md").read_text(encoding="utf-8")
    if "05-operator-compliance-registry-ui.md" not in readme:
        errors.append("adm-01/README.md: missing link to 05-operator-compliance-registry-ui.md")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(
            f"ADM-01 compliance registry UI contract failed ({len(errors)} issue(s)).",
            file=sys.stderr,
        )
        return 1

    print(
        "ADM-01 compliance registry UI tip contract OK "
        "(counsel UNVERIFIED_BY_DEFAULT; commercial activation withheld)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
