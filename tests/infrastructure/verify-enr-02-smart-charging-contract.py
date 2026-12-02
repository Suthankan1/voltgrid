"""Mac gate: ENR-02 smart charging stays planning-only; live dispatch DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V46__smart_charging_schedule_foundation.sql": [
        "CREATE TABLE smart_charging_schedules",
        "Live profile dispatch stays DISABLED",
        "readiness_guaranteed BOOLEAN NOT NULL DEFAULT FALSE",
        "chk_scs_readiness_gate CHECK (readiness_guaranteed = FALSE)",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/load/SmartChargingDispatchMode.java": [
        "enum SmartChargingDispatchMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/load/SmartChargingService.java": [
        "class SmartChargingService",
        "SmartChargingDispatchMode.DISABLED",
        "DISPATCH_MODE",
        "readiness never guaranteed",
        "Smart charging dispatch is DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/SmartChargingStatusView.java": [
        "boolean liveProfileDispatchAllowed",
        "boolean readinessGuaranteeAllowed",
        "mode != SmartChargingDispatchMode.DISABLED",
        "true,\n                false",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/SmartChargingGraphQlController.java": [
        "smartChargingStatus",
        "planSmartChargingSchedule",
        "Live SetChargingProfile dispatch stays DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "smartChargingStatus(organizationId: ID!): SmartChargingStatus!",
        "readinessGuaranteeAllowed: Boolean!",
        "readinessGuaranteed: Boolean!",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/SmartChargingGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "liveProfileDispatchAllowed",
        "readinessGuaranteeAllowed",
        "readinessGuaranteed",
        "isEqualTo(false)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/load/SmartChargingServiceTests.java": [
        "class SmartChargingServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/SmartChargingMigrationTests.java": [
        "class SmartChargingMigrationTests",
    ],
    "apps/operator-web/src/lib/smart-charging-policy.ts": [
        'SmartChargingDispatchMode = "DISABLED"',
        'SMART_CHARGING_DISPATCH_MODE: SmartChargingDispatchMode = "DISABLED"',
        "mayDispatchLiveSmartChargingProfile",
        "mayClaimReadinessGuarantee",
        "return false;",
    ],
    "apps/operator-web/tests/smart-charging-policy.test.mjs": [
        "smart-charging-policy",
    ],
    "docs/audit/verification/enr-02/01-smart-charging-foundation.md": [
        "SmartChargingDispatchMode.DISABLED",
        "V46__smart_charging_schedule_foundation.sql",
    ],
    "docs/audit/verification/enr-02/03-smart-charging-graphql-surface.md": [
        "smartChargingStatus",
        "DISABLED",
    ],
    "docs/audit/verification/enr-02/04-smart-charging-tip-regression.md": [
        "Tip SHA",
        "SmartChargingDispatchMode.DISABLED",
        "No live SetChargingProfile",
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
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/SmartChargingGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("smartChargingStatus.dispatchMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("smartChargingStatus.liveProfileDispatchAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("smartChargingStatus.readinessGuaranteeAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("planSmartChargingSchedule.readinessGuaranteed").entity(Boolean.class).isEqualTo(false)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/SmartChargingStatusView.java"
    ).read_text(encoding="utf-8")
    if "true,\n                false\n        )" not in status:
        errors.append("SmartChargingStatusView must keep readinessGuaranteeAllowed false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"ENR-02 smart charging contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("ENR-02 smart charging tip contract OK (dispatch DISABLED; readiness never guaranteed).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
