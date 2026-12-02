"""Mac gate: VG-202 R.6 historical ownership mapping fences stay wired."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V18__quarantine_unverified_legacy_station_ownership.sql": [
        "SET organization_id = NULL, site_id = NULL",
        "org_voltgrid_default",
        "fk_charging_station_site_organization",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationGraphQlController.java": [
        "mapStation",
        "Permission.STATION_REGISTER",
        '"STATION_MAPPED"',
        "PLATFORM_ADMIN",
        "previousOrganizationId",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/StationRegistrationService.java": [
        "public ChargingStation mapStation(",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/security/AdministrativeAuditService.java": [
        "public static String metadata(",
        '"[REDACTED]"',
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/MultiTenantStationGraphQlTests.java": [
        "mapStation",
        'eq("STATION_MAPPED")',
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/HistoricalStationMigrationTests.java": [
        "class HistoricalStationMigrationTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/security/AdministrativeAuditServiceTests.java": [
        '"STATION_MAPPED"',
    ],
    "docs/audit/verification/vg-202/final-acceptance/06-ownership-mapping-and-audit-lifecycle.md": [
        "mapStation",
        "STATION_MAPPED",
    ],
    "docs/audit/verification/vg-202/final-acceptance/18-ownership-mapping-historical-tip-regression.md": [
        "Tip SHA",
        "mapStation",
        "STATION_MAPPED",
        "V18__quarantine_unverified_legacy_station_ownership.sql",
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

    controller = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationGraphQlController.java"
    ).read_text(encoding="utf-8")
    for fence in (
        "Permission.STATION_REGISTER",
        "Reassigning station from another organization requires platform admin",
        "Active site access required in organization",
    ):
        if fence not in controller:
            errors.append(f"mapStation missing fence: {fence}")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-202 ownership-mapping contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-202 ownership mapping tip contract OK (mapStation fences + STATION_MAPPED + V18 quarantine).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
