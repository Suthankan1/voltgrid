"""Mac gate: ADM-03 complaint intake UI stays fail-closed (no SLA/messaging invent)."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "apps/operator-web/src/lib/complaint-support-policy.ts": [
        'DISABLED: "DISABLED"',
        "UNVERIFIED_BY_COUNSEL",
        "mayDisplayComplaintSlaTimers",
        "maySendComplaintMessages",
    ],
    "apps/operator-web/src/lib/complaint-support-api.ts": [
        "complaintSupportStatus",
        "intakeComplaint",
        "attachments: []",
    ],
    "apps/operator-web/src/lib/complaint-intake-actions.ts": [
        "submitComplaintIntake",
        "intakeComplaint",
    ],
    "apps/operator-web/src/components/help/complaint-intake-form.tsx": [
        "File a complaint",
        "CUSTOMER_COMPLAINT",
        "No counsel deadlines are displayed",
    ],
    "apps/operator-web/src/app/(operator)/help/page.tsx": [
        "getComplaintSupportStatus",
        "HelpView",
    ],
    "apps/operator-web/tests/complaint-support-policy.test.mjs": [
        "complaint SLA and messaging stay DISABLED",
    ],
    "apps/operator-web/tests/complaint-support-api.test.mjs": [
        "intake mutation returns durable reference codes",
    ],
    "apps/operator-web/tests/help-components.test.mjs": [
        "File a complaint",
    ],
    "docs/audit/verification/adm-03/04-complaint-intake-ui.md": [
        "intakeComplaint",
        "DISABLED",
        "UNVERIFIED_BY_COUNSEL",
    ],
    "services/operations-service/src/main/resources/graphql/schema.graphqls": [
        "intakeComplaint(input: IntakeComplaintInput!): ComplaintIntakeResult!",
        "complaintSupportStatus",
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

    form = (root / "apps/operator-web/src/components/help/complaint-intake-form.tsx").read_text(
        encoding="utf-8"
    )
    if "@" in form and "support@" in form.lower():
        errors.append("complaint form must not invent support emails")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"ADM-03 complaint intake UI contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("ADM-03 complaint intake UI contract OK (gates DISABLED; no counsel invent).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
