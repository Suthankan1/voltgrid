"""Mac gate: DRV-03 vehicle profiles stay unverified-catalogue; no curve/range claims."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V36__driver_vehicle_profile_foundation.sql": [
        "CREATE TABLE vehicle_catalogue_entries",
        "CREATE TABLE driver_vehicles",
        "never invent charge curve or range",
        "verification_status VARCHAR(32) NOT NULL DEFAULT 'UNVERIFIED'",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/vehicle/VehicleCatalogueMode.java": [
        "enum VehicleCatalogueMode",
        "UNVERIFIED_ONLY",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/vehicle/DriverVehicleService.java": [
        "class DriverVehicleService",
        "VehicleCatalogueMode.UNVERIFIED_ONLY",
        "CATALOGUE_MODE",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/VehicleCatalogueStatusView.java": [
        "boolean verifiedCataloguePromotionEnabled",
        "boolean chargeCurveClaimAllowed",
        "boolean arrivalRangeClaimAllowed",
        "false,\n                false,\n                false",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/DriverVehicleGraphQlController.java": [
        "vehicleCatalogueStatus",
        "evaluateEvseCompatibility",
        "Catalogue mode stays UNVERIFIED_ONLY",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "vehicleCatalogueStatus(organizationId: ID!): VehicleCatalogueStatus!",
        "catalogueMode stays UNVERIFIED_ONLY",
        "chargeCurveClaimAllowed: Boolean!",
        "arrivalRangeClaimAllowed: Boolean!",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/DriverVehicleGraphQlControllerTests.java": [
        'isEqualTo("UNVERIFIED_ONLY")',
        "verifiedCataloguePromotionEnabled",
        "chargeCurveClaimAllowed",
        'isEqualTo("UNKNOWN")',
        "isEqualTo(false)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/vehicle/DriverVehicleServiceTests.java": [
        "class DriverVehicleServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/DriverVehicleProfileMigrationTests.java": [
        "class DriverVehicleProfileMigrationTests",
    ],
    "apps/driver-web/src/lib/vehicle-compatibility-policy.ts": [
        'VehicleCatalogueMode = "UNVERIFIED_ONLY"',
        'VEHICLE_CATALOGUE_MODE: VehicleCatalogueMode = "UNVERIFIED_ONLY"',
        "mayClaimChargeCurveOrRange",
        "return false;",
    ],
    "apps/driver-web/tests/vehicle-compatibility-policy.test.mjs": [
        "vehicle-compatibility-policy",
    ],
    "docs/audit/verification/drv-03/01-vehicle-profile-foundation.md": [
        "VehicleCatalogueMode.UNVERIFIED_ONLY",
        "V36__driver_vehicle_profile_foundation.sql",
    ],
    "docs/audit/verification/drv-03/03-vehicle-graphql-surface.md": [
        "vehicleCatalogueStatus",
        "UNVERIFIED_ONLY",
    ],
    "docs/audit/verification/drv-03/04-vehicle-profile-tip-regression.md": [
        "Tip SHA",
        "VehicleCatalogueMode.UNVERIFIED_ONLY",
        "charge curve / arrival range claims always false",
    ],
    "docs/audit/verification/drv-03/05-vehicle-list-ui-wire.md": [
        "driverVehicles",
        "vehicleCatalogueStatus",
        "UNVERIFIED_ONLY",
        "Charge curve and arrival range claims stay **false**",
    ],
    "apps/driver-web/src/lib/driver-vehicle-api.ts": [
        "getDriverVehicles",
        "driverVehicles(organizationId: $organizationId)",
        "UNVERIFIED_ONLY",
    ],
    "apps/driver-web/src/app/vehicles/page.tsx": [
        "getDriverVehicles",
        "UNVERIFIED_ONLY",
        "Charge curve / arrival range claims withheld",
    ],
    "apps/driver-web/src/lib/driver-chrome-model.ts": [
        "buildVehiclesChromeModel",
        "chargeCurveClaimAllowed: false",
        "arrivalRangeClaimAllowed: false",
    ],
    "apps/driver-web/tests/driver-vehicle-api.test.mjs": [
        "fetches driverVehicles under UNVERIFIED_ONLY catalogue",
        "refuses suspicious verified catalogue enablement",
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
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/DriverVehicleGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("vehicleCatalogueStatus.catalogueMode").entity(String.class).isEqualTo("UNVERIFIED_ONLY")',
        '.path("vehicleCatalogueStatus.verifiedCataloguePromotionEnabled").entity(Boolean.class).isEqualTo(false)',
        '.path("vehicleCatalogueStatus.chargeCurveClaimAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("evaluateEvseCompatibility.decision").entity(String.class).isEqualTo("UNKNOWN")',
        '.path("evaluateEvseCompatibility.chargeCurveClaimAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("evaluateEvseCompatibility.arrivalRangeClaimAllowed").entity(Boolean.class).isEqualTo(false)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/VehicleCatalogueStatusView.java"
    ).read_text(encoding="utf-8")
    if "false,\n                false,\n                false\n        )" not in status:
        errors.append("VehicleCatalogueStatusView must keep promotion/curve/range claims false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"DRV-03 vehicle profile contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("DRV-03 vehicle profile tip contract OK (UNVERIFIED_ONLY; no curve/range claims).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
