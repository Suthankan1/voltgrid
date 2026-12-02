"""Mac gate: OPS-06 predictive maintenance — AutomatedShutdown DISABLED; SHADOW alerts."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/operations-service/src/main/resources/db/migration/V12__predictive_maintenance_foundation.sql": [
        "CREATE TABLE maintenance_anomaly_alerts",
        "Automated equipment shutdown stays DISABLED",
        "DEFAULT 'SHADOW'",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/domain/maintenance/AutomatedShutdownMode.java": [
        "DISABLED",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/maintenance/PredictiveMaintenanceService.java": [
        "AUTOMATED_SHUTDOWN_MODE = AutomatedShutdownMode.DISABLED",
        "AnomalyAlertMode.SHADOW",
        "Automated shutdown is DISABLED; shadow alerts require human validation",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/PredictiveMaintenanceStatusView.java": [
        "PredictiveMaintenanceService.AUTOMATED_SHUTDOWN_MODE.name()",
        "false",
        "AnomalyAlertMode.SHADOW.name()",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/PredictiveMaintenanceGraphQlController.java": [
        "AutomatedShutdownMode stays DISABLED",
        "predictiveMaintenanceStatus",
        "maintenanceAnomalyAlerts",
        "reviewMaintenanceAnomalyAlert",
    ],
    "services/operations-service/src/main/resources/graphql/schema.graphqls": [
        "predictiveMaintenanceStatus(organizationId: String): PredictiveMaintenanceStatus!",
        "automatedShutdownMode stays DISABLED; SHADOW alerts never actuate equipment",
        "Always false while AutomatedShutdownMode is DISABLED",
        "Always SHADOW in this foundation — alerts are advisory only",
    ],
    "apps/operator-web/src/lib/predictive-maintenance-policy.ts": [
        'export type AutomatedShutdownMode = "DISABLED"',
        'export type AnomalyAlertMode = "SHADOW"',
        "mayAutomateEquipmentShutdown",
        "isOperatorFacingPredictionEnabled",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/application/maintenance/PredictiveMaintenanceServiceTests.java": [
        "class PredictiveMaintenanceServiceTests",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/api/graphql/PredictiveMaintenanceGraphQlControllerTests.java": [
        "class PredictiveMaintenanceGraphQlControllerTests",
    ],
    "apps/operator-web/tests/predictive-maintenance-policy.test.mjs": [
        "DISABLED",
        "SHADOW",
    ],
    "docs/audit/verification/ops-06/01-predictive-maintenance-foundation.md": [
        "AutomatedShutdownMode.DISABLED",
    ],
    "docs/audit/verification/ops-06/03-anomaly-graphql-surface.md": [
        "`AutomatedShutdownMode` stays DISABLED",
        "alerts remain SHADOW",
    ],
    "docs/audit/verification/ops-06/04-predictive-maintenance-tip-regression.md": [
        "Tip SHA",
        "AutomatedShutdownMode.DISABLED",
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

    service = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/application/maintenance/PredictiveMaintenanceService.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in service:
        errors.append("PredictiveMaintenanceService must not wire CommercialActivationGate")

    status = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/PredictiveMaintenanceStatusView.java"
    ).read_text(encoding="utf-8")
    body = status.split("current()", 1)[-1]
    if "true," in body.split("false", 1)[0]:
        errors.append("PredictiveMaintenanceStatusView.current must keep automatedShutdownAllowed false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(
            f"OPS-06 predictive maintenance contract failed ({len(errors)} issue(s)).",
            file=sys.stderr,
        )
        return 1

    print(
        "OPS-06 predictive maintenance tip contract OK "
        "(AutomatedShutdown DISABLED; SHADOW alerts; human review)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
