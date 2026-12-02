"""Mac gate: FLT-01 fleet portal stays finance-DISABLED and fail-closed on tip.

Static checks only — no fleet pilot UI, corporate billing, OCPI, or commercial enablement.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V37__fleet_depot_foundation.sql": [
        "CREATE TABLE fleets",
        "fleet_vehicle_assignments",
        "organization_id",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/infrastructure/persistence/jpa/JpaFleetStore.java": [
        "class JpaFleetStore",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/fleet/FleetPortalService.java": [
        "FINANCE_VIEW_MODE = FleetFinanceViewMode.DISABLED",
        "VehicleReadinessFreshness.MISSING",
        "VehicleReadinessFreshness.STALE",
        "FleetFinanceDisabledException",
        "public Fleet createFleet(",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/FleetPortalGraphQlController.java": [
        "public FleetPortalStatusView fleetPortalStatus(",
        "public List<FleetView> fleets(",
        "public List<FleetVehicleAssignmentView> fleetAssignmentHistory(",
        "public VehicleReadinessSnapshotView fleetVehicleReadiness(",
        "public FleetFinanceView fleetFinanceView(",
        "public FleetView createFleet(",
        "public FleetVehicleAssignmentView assignFleetVehicle(",
        "Permission.ORG_READ",
        "Permission.ORG_MANAGE",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "fleetPortalStatus(organizationId: ID!): FleetPortalStatus!",
        "fleets(organizationId: ID!): [Fleet!]!",
        "fleetAssignmentHistory(organizationId: ID!, fleetId: ID!): [FleetVehicleAssignment!]!",
        "fleetVehicleReadiness(input: FleetVehicleReadinessInput!): VehicleReadinessSnapshot!",
        "fleetFinanceView(organizationId: ID!, fleetId: ID!): FleetFinanceView!",
        "createFleet(input: CreateFleetInput!): Fleet!",
        "assignFleetVehicle(input: AssignFleetVehicleInput!): FleetVehicleAssignment!",
    ],
    "apps/operator-web/src/lib/fleet-portal-policy.ts": [
        'FleetFinanceViewMode = "DISABLED"',
        "FLEET_FINANCE_VIEW_MODE",
        "mayShowFleetFinanceViews",
        "mayInventVehicleReadiness",
        "return false",
    ],
    "apps/operator-web/tests/fleet-portal-policy.test.mjs": [
        "FLEET_FINANCE_VIEW_MODE",
        "DISABLED",
        "mayShowFleetFinanceViews",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/fleet/FleetPortalServiceTests.java": [
        "class FleetPortalServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/fleet/JpaFleetStoreIntegrationTests.java": [
        "class JpaFleetStoreIntegrationTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/FleetPortalGraphQlControllerTests.java": [
        "class FleetPortalGraphQlControllerTests",
    ],
    "docs/audit/verification/flt-01/01-fleet-depot-foundation.md": [
        "FleetFinanceViewMode.DISABLED",
    ],
    "docs/audit/verification/flt-01/02-jpa-fleet-store.md": [
        "JpaFleetStore",
    ],
    "docs/audit/verification/flt-01/03-fleet-portal-graphql-surface.md": [
        "fleetPortalStatus",
        "DISABLED",
    ],
    "docs/audit/verification/flt-01/04-fleet-portal-tip-regression.md": [
        "Tip SHA",
        "22d55332",
        "DISABLED",
        "MISSING",
        "STALE",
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

    readme = root / "docs/audit/verification/flt-01/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        for link in (
            "01-fleet-depot-foundation.md",
            "02-jpa-fleet-store.md",
            "03-fleet-portal-graphql-surface.md",
            "04-fleet-portal-tip-regression.md",
        ):
            if link not in text:
                errors.append(f"flt-01/README.md: missing link to {link}")
    else:
        errors.append("missing flt-01/README.md")

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/fleet/FleetPortalService.java"
    )
    if service.is_file():
        text = service.read_text(encoding="utf-8")
        if "FINANCE_VIEW_MODE = FleetFinanceViewMode.ENABLED" in text:
            errors.append("FleetPortalService: finance must stay DISABLED")
        if "FleetFinanceViewMode.DISABLED" not in text:
            errors.append("FleetPortalService: DISABLED finance mode missing")

    policy = root / "apps/operator-web/src/lib/fleet-portal-policy.ts"
    if policy.is_file():
        text = policy.read_text(encoding="utf-8")
        invent = text.find("mayInventVehicleReadiness")
        if invent >= 0 and "return true" in text[invent : invent + 120]:
            errors.append("fleet-portal-policy.mayInventVehicleReadiness must remain false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"FLT-01 fleet portal contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("FLT-01 V37 + JpaFleetStore + GraphQL portal anchors present.")
    print("Finance stays DISABLED; MISSING/STALE readiness never invents SoC.")
    print("Still not claimed: fleet pilot UI, corporate billing, OCPI, #41 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
