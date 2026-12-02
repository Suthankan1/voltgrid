"""Mac gate: OPS-06 predictive maintenance stays shadow-only; automated shutdown DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/operations-service/src/main/resources/db/migration/V12__predictive_maintenance_foundation.sql": [
        "CREATE TABLE maintenance_anomaly_alerts",
        "Automated equipment shutdown stays DISABLED",
        "mode VARCHAR(32) NOT NULL DEFAULT 'SHADOW'",
        "no automated shutdown",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/domain/maintenance/AutomatedShutdownMode.java": [
        "enum AutomatedShutdownMode",
        "DISABLED",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/domain/maintenance/AnomalyAlertMode.java": [
        "enum AnomalyAlertMode",
        "SHADOW",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/maintenance/PredictiveMaintenanceService.java": [
        "class PredictiveMaintenanceService",
        "AutomatedShutdownMode.DISABLED",
        "AUTOMATED_SHUTDOWN_MODE",
        "AnomalyAlertMode.SHADOW",
        "Automated shutdown is DISABLED",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/PredictiveMaintenanceStatusView.java": [
        "boolean automatedShutdownAllowed",
        "false,\n                AnomalyAlertMode.SHADOW.name()",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/MaintenanceAnomalyAlertView.java": [
        "boolean automatedShutdownAllowed",
        "false\n        )",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/PredictiveMaintenanceGraphQlController.java": [
        "predictiveMaintenanceStatus",
        "maintenanceAnomalyAlerts",
        "AutomatedShutdownMode stays DISABLED",
    ],
    "services/operations-service/src/main/resources/graphql/schema.graphqls": [
        "predictiveMaintenanceStatus(organizationId: String): PredictiveMaintenanceStatus!",
        "automatedShutdownMode stays DISABLED",
        "automatedShutdownAllowed: Boolean!",
        "Always SHADOW",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/api/graphql/PredictiveMaintenanceGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        'isEqualTo("SHADOW")',
        "automatedShutdownAllowed",
        "isEqualTo(false)",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/application/maintenance/PredictiveMaintenanceServiceTests.java": [
        "class PredictiveMaintenanceServiceTests",
        "AutomatedShutdownMode.DISABLED",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/persistence/PredictiveMaintenanceMigrationTests.java": [
        "class PredictiveMaintenanceMigrationTests",
    ],
    "apps/operator-web/src/lib/predictive-maintenance-policy.ts": [
        'AutomatedShutdownMode = "DISABLED"',
        'AUTOMATED_SHUTDOWN_MODE: AutomatedShutdownMode = "DISABLED"',
        'ANOMALY_ALERT_MODE: AnomalyAlertMode = "SHADOW"',
        "mayAutomateEquipmentShutdown",
        "isOperatorFacingPredictionEnabled",
        "return false;",
    ],
    "apps/operator-web/tests/predictive-maintenance-policy.test.mjs": [
        "predictive-maintenance-policy",
        "AUTOMATED_SHUTDOWN_MODE",
    ],
    "docs/audit/verification/ops-06/01-predictive-maintenance-foundation.md": [
        "AutomatedShutdownMode.DISABLED",
        "V12__predictive_maintenance_foundation.sql",
    ],
    "docs/audit/verification/ops-06/03-anomaly-graphql-surface.md": [
        "predictiveMaintenanceStatus",
        "stays DISABLED",
        "automatedShutdownAllowed",
    ],
    "docs/audit/verification/ops-06/04-predictive-maintenance-tip-regression.md": [
        "Tip SHA",
        "AutomatedShutdownMode.DISABLED",
        "No automated equipment shutdown",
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
        / "services/operations-service/src/test/java/com/voltgrid/operations/api/graphql/PredictiveMaintenanceGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("predictiveMaintenanceStatus.automatedShutdownMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("predictiveMaintenanceStatus.automatedShutdownAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("predictiveMaintenanceStatus.alertMode").entity(String.class).isEqualTo("SHADOW")',
        '.path("maintenanceAnomalyAlerts[0].automatedShutdownAllowed").entity(Boolean.class).isEqualTo(false)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    status = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/PredictiveMaintenanceStatusView.java"
    ).read_text(encoding="utf-8")
    if "false,\n                AnomalyAlertMode.SHADOW.name()\n        )" not in status:
        errors.append("PredictiveMaintenanceStatusView must keep automatedShutdownAllowed false and SHADOW mode")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"OPS-06 predictive maintenance contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("OPS-06 predictive maintenance tip contract OK (automated shutdown DISABLED; SHADOW alerts only).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
