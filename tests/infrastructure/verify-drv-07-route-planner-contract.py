"""Mac gate: DRV-07 route planner stays synthetic; licensed provider DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V44__route_planner_foundation.sql": [
        "CREATE TABLE route_plan_requests",
        "Live licensed routing provider stays DISABLED",
        "no guaranteed arrival SoC/availability",
        "REJECTED_PROVIDER_DISABLED",
        "PLANNED_SYNTHETIC",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/routing/LicensedRoutingProviderMode.java": [
        "enum LicensedRoutingProviderMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/routing/RoutePlannerService.java": [
        "class RoutePlannerService",
        "LicensedRoutingProviderMode.DISABLED",
        "PROVIDER_MODE",
        "never guarantee SoC or charger availability",
        "Synthetic plan while licensed provider DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/RoutePlannerStatusView.java": [
        "boolean liveProviderAllowed",
        "boolean arrivalSocGuaranteed",
        "boolean chargerAvailabilityGuaranteed",
        "mode != LicensedRoutingProviderMode.DISABLED",
        "false,\n                false",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/RoutePlannerGraphQlController.java": [
        "routePlannerStatus",
        "planRoute",
        "Licensed provider stays DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "routePlannerStatus(organizationId: ID!): RoutePlannerStatus!",
        "licensedRoutingProviderMode: String!",
        "arrivalSocGuaranteed: Boolean!",
        "chargerAvailabilityGuaranteed: Boolean!",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/RoutePlannerGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "liveProviderAllowed",
        "arrivalSocGuaranteed",
        "isEqualTo(false)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/routing/RoutePlannerServiceTests.java": [
        "class RoutePlannerServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/RoutePlannerMigrationTests.java": [
        "class RoutePlannerMigrationTests",
    ],
    "apps/driver-web/src/lib/route-planner-policy.ts": [
        'LicensedRoutingProviderMode = "DISABLED"',
        'LICENSED_ROUTING_PROVIDER_MODE: LicensedRoutingProviderMode = "DISABLED"',
        "mayClaimGuaranteedArrivalSoc",
        "mayClaimGuaranteedChargerAvailability",
        "return false;",
    ],
    "apps/driver-web/tests/route-planner-policy.test.mjs": [
        "route-planner-policy",
    ],
    "docs/audit/verification/drv-07/01-route-planner-foundation.md": [
        "LicensedRoutingProviderMode.DISABLED",
        "V44__route_planner_foundation.sql",
    ],
    "docs/audit/verification/drv-07/03-route-planner-graphql-surface.md": [
        "routePlannerStatus",
        "provider DISABLED",
    ],
    "docs/audit/verification/drv-07/04-route-planner-tip-regression.md": [
        "Tip SHA",
        "LicensedRoutingProviderMode.DISABLED",
        "No live routing provider",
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
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/RoutePlannerGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("routePlannerStatus.licensedRoutingProviderMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("routePlannerStatus.liveProviderAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("routePlannerStatus.arrivalSocGuaranteed").entity(Boolean.class).isEqualTo(false)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/RoutePlannerStatusView.java"
    ).read_text(encoding="utf-8")
    if "false,\n                false\n        )" not in status:
        errors.append("RoutePlannerStatusView must keep SoC/availability guarantees false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"DRV-07 route planner contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("DRV-07 route planner tip contract OK (licensed provider DISABLED; no SoC/availability guarantees).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
