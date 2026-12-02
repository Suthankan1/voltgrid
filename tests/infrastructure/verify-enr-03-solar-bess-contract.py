"""Mac gate: ENR-03 solar/BESS stays shadow-only; live inverter dispatch DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V48__solar_bess_foundation.sql": [
        "CREATE TABLE site_solar_bess_snapshots",
        "Live inverter/partner dispatch stays DISABLED",
        "safe fallback on missing/stale telemetry",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/load/SolarBessDispatchMode.java": [
        "enum SolarBessDispatchMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/load/SolarBessService.java": [
        "class SolarBessService",
        "SolarBessDispatchMode.DISABLED",
        "DISPATCH_MODE",
        "Solar/BESS dispatch is DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/SolarBessStatusView.java": [
        "boolean liveInverterDispatchAllowed",
        "mode != SolarBessDispatchMode.DISABLED",
        "true,\n                true",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/SolarBessGraphQlController.java": [
        "solarBessStatus",
        "planSolarBessOptimization",
        "Live inverter dispatch stays DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "solarBessStatus(organizationId: ID!): SolarBessStatus!",
        "liveInverterDispatchAllowed: Boolean!",
        "liveDispatchAuthorized: Boolean!",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/SolarBessGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "liveInverterDispatchAllowed",
        "liveDispatchAuthorized",
        "isEqualTo(false)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/load/SolarBessServiceTests.java": [
        "class SolarBessServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/SolarBessMigrationTests.java": [
        "class SolarBessMigrationTests",
    ],
    "apps/operator-web/src/lib/solar-bess-policy.ts": [
        'SolarBessDispatchMode = "DISABLED"',
        'SOLAR_BESS_DISPATCH_MODE: SolarBessDispatchMode = "DISABLED"',
        "mayDispatchLiveSolarBessSetpoint",
        "mayAuthorizePartnerIntegration",
        "return false;",
    ],
    "apps/operator-web/tests/solar-bess-policy.test.mjs": [
        "solar-bess-policy",
    ],
    "docs/audit/verification/enr-03/01-solar-bess-foundation.md": [
        "SolarBessDispatchMode.DISABLED",
        "V48__solar_bess_foundation.sql",
    ],
    "docs/audit/verification/enr-03/03-solar-bess-graphql-surface.md": [
        "solarBessStatus",
        "DISABLED",
    ],
    "docs/audit/verification/enr-03/04-solar-bess-tip-regression.md": [
        "Tip SHA",
        "SolarBessDispatchMode.DISABLED",
        "No live inverter/partner setpoint",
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
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/SolarBessGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("solarBessStatus.dispatchMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("solarBessStatus.liveInverterDispatchAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("planSolarBessOptimization.liveDispatchAuthorized").entity(Boolean.class).isEqualTo(false)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/SolarBessStatusView.java"
    ).read_text(encoding="utf-8")
    if "mode != SolarBessDispatchMode.DISABLED" not in status:
        errors.append("SolarBessStatusView must gate liveInverterDispatchAllowed on DISABLED")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"ENR-03 solar/BESS contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("ENR-03 solar/BESS tip contract OK (dispatch DISABLED; shadow planning only).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
