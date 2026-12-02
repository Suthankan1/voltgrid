"""Mac gate: ADM-03 complaint/support stays messaging/SLA fail-closed."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/operations-service/src/main/java/com/voltgrid/operations/domain/complaint/ComplaintSlaPolicyMode.java": [
        "enum ComplaintSlaPolicyMode",
        "DISABLED",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/domain/complaint/ComplaintSlaPolicyVerificationStatus.java": [
        "UNVERIFIED_BY_COUNSEL",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/domain/complaint/ComplaintMessagingMode.java": [
        "enum ComplaintMessagingMode",
        "DISABLED",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/complaint/ComplaintSlaPolicyService.java": [
        "class ComplaintSlaPolicyService",
        "ComplaintSlaPolicyMode.DISABLED",
        "UNVERIFIED_BY_COUNSEL",
        "mayDisplaySlaTimers()",
        "Optional.empty()",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/complaint/ComplaintIntakeService.java": [
        "class ComplaintIntakeService",
        "PartnerIntegrationMode.DISABLED",
        "ComplaintMessagingMode.DISABLED",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/complaint/NoOpComplaintMessagingPort.java": [
        "class NoOpComplaintMessagingPort",
        "Paid messaging remains disabled",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/complaint/ComplaintAttachmentPolicy.java": [
        "class ComplaintAttachmentPolicy",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/ComplaintSupportStatusView.java": [
        "messagingEnabled",
        "slaTimersEnabled",
        "ComplaintIntakeService.MESSAGING_MODE != ComplaintMessagingMode.DISABLED",
        "slaPolicy.mayDisplaySlaTimers()",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/ComplaintGraphQlController.java": [
        "complaintSupportStatus",
        "intakeComplaint",
        "Messaging and counsel-approved SLA calendars stay DISABLED",
    ],
    "services/operations-service/src/main/resources/graphql/schema.graphqls": [
        "complaintSupportStatus(organizationId: String): ComplaintSupportStatus!",
        "intakeComplaint(input: IntakeComplaintInput!): ComplaintIntakeResult!",
        "Paid messaging and counsel-approved SLA calendars stay DISABLED",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/api/graphql/ComplaintGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        'isEqualTo("UNVERIFIED_BY_COUNSEL")',
        "messagingEnabled",
        "slaTimersEnabled",
        "isEqualTo(false)",
    ],
    "apps/driver-web/src/lib/support-complaint-policy.ts": [
        'DISABLED: "DISABLED"',
        "mayDisplayComplaintSlaTimers",
        "maySendComplaintMessages",
    ],
    "apps/driver-web/tests/support-complaint-policy.test.mjs": [
        "support-complaint-policy",
    ],
    "docs/audit/verification/adm-03/01-complaint-support-foundation.md": [
        "ComplaintIntakeService",
        "DISABLED",
    ],
    "docs/audit/verification/adm-03/02-complaint-graphql-surface.md": [
        "complaintSupportStatus",
        "UNVERIFIED_BY_COUNSEL",
    ],
    "docs/audit/verification/adm-03/03-complaint-support-tip-regression.md": [
        "Tip SHA",
        "UNVERIFIED_BY_COUNSEL",
        "ComplaintMessagingMode",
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

    gql = (
        root
        / "services/operations-service/src/test/java/com/voltgrid/operations/api/graphql/ComplaintGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("complaintSupportStatus.partnerIntegrationMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("complaintSupportStatus.messagingMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("complaintSupportStatus.messagingEnabled").entity(Boolean.class).isEqualTo(false)',
        '.path("complaintSupportStatus.slaPolicyMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("complaintSupportStatus.slaVerificationStatus").entity(String.class).isEqualTo("UNVERIFIED_BY_COUNSEL")',
        '.path("complaintSupportStatus.slaTimersEnabled").entity(Boolean.class).isEqualTo(false)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    sla = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/application/complaint/ComplaintSlaPolicyService.java"
    ).read_text(encoding="utf-8")
    if "return Optional.empty();" not in sla:
        errors.append("ComplaintSlaPolicyService must not invent counsel deadlines")

    policy = (root / "apps/driver-web/src/lib/support-complaint-policy.ts").read_text(encoding="utf-8")
    if 'ComplaintSlaPolicyMode.DISABLED !== "DISABLED"' not in policy:
        errors.append("driver mayDisplayComplaintSlaTimers must stay false via DISABLED mode")
    if 'ComplaintMessagingMode.DISABLED !== "DISABLED"' not in policy:
        errors.append("driver maySendComplaintMessages must stay false via DISABLED mode")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"ADM-03 complaint/support contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("ADM-03 complaint/support tip contract OK (messaging/SLA gates DISABLED).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
