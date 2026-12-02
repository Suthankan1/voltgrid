"""Mac gate: OPS-02 incident/ticket stays gates-DISABLED (no offline→fault / auto-intake)."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/operations-service/src/main/resources/db/migration/V8__operational_ticket_foundation.sql": [
        "CREATE TABLE operational_tickets",
        "CREATE TABLE operational_ticket_transitions",
        "do not infer fault from offline alone",
        "CommercialActivationGate remain disabled/unwired",
        "CHECK (status IN ('OPEN', 'ASSIGNED', 'RESOLVED', 'CLOSED'))",
        "CHECK (source IN ('CUSTOMER_COMPLAINT', 'OPERATOR_REPORT', 'OBSERVABILITY_ALERT'))",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/ticket/OperationalTicketIntakeService.java": [
        "PARTNER_INTEGRATION_MODE = PartnerIntegrationMode.DISABLED",
        "must not create tickets by inferring fault solely from offline status",
        "observability auto-intake remains disabled in this foundation",
        "OperationalTicketSource.OBSERVABILITY_ALERT",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/ticket/OperationalTicketTransitionService.java": [
        "public OperationalTicket assign(",
        "public OperationalTicket resolve(",
        "public OperationalTicket close(",
        "public OperationalTicket reopen(",
        "concurrent update detected; expected version=",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/domain/ticket/PartnerIntegrationMode.java": [
        "DISABLED",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/OperationalTicketPartnerModeView.java": [
        "observabilityAutoIntakeEnabled",
        "partnerBridgeEnabled",
        "OperationalTicketIntakeService.PARTNER_INTEGRATION_MODE.name()",
        "false,\n                false",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/OperationalTicketGraphQlController.java": [
        "PartnerIntegrationMode stays DISABLED",
        "intakeOperationalTicket",
        "assignOperationalTicket",
        "resolveOperationalTicket",
        "closeOperationalTicket",
        "reopenOperationalTicket",
    ],
    "services/operations-service/src/main/resources/graphql/schema.graphqls": [
        "operationalTicketPartnerMode",
        "intakeOperationalTicket",
        "PartnerIntegrationMode stays DISABLED",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/application/ticket/OperationalTicketIntakeServiceTests.java": [
        "class OperationalTicketIntakeServiceTests",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/application/ticket/OperationalTicketTransitionServiceTests.java": [
        "class OperationalTicketTransitionServiceTests",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/api/graphql/OperationalTicketGraphQlControllerTests.java": [
        "class OperationalTicketGraphQlControllerTests",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/persistence/OperationalTicketMigrationTests.java": [
        "class OperationalTicketMigrationTests",
    ],
    "docs/audit/verification/ops-02/01-operational-ticket-foundation.md": [
        "PartnerIntegrationMode.DISABLED",
        "rejects offline-only fault inference",
    ],
    "docs/audit/verification/ops-02/03-operational-ticket-graphql-surface.md": [
        "`PartnerIntegrationMode` stays DISABLED",
        "intakeOperationalTicket",
    ],
    "docs/audit/verification/ops-02/04-incident-ticket-tip-regression.md": [
        "Tip SHA",
        "gates DISABLED",
        "CommercialActivationGate",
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

    partner = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/OperationalTicketPartnerModeView.java"
    ).read_text(encoding="utf-8")
    body = partner.split("public static OperationalTicketPartnerModeView current()", 1)[-1]
    if "true" in body:
        errors.append(
            "OperationalTicketPartnerModeView.current must keep partnerBridge/auto-intake false"
        )

    intake = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/application/ticket/OperationalTicketIntakeService.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in intake:
        errors.append("intake must not wire CommercialActivationGate")

    controller = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/OperationalTicketGraphQlController.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in controller:
        errors.append("GraphQL ticket controller must not wire CommercialActivationGate")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"OPS-02 incident/ticket contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "OPS-02 incident/ticket tip contract OK "
        "(PartnerIntegrationMode DISABLED; no offline→fault; no observability auto-intake)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
