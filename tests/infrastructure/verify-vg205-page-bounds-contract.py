"""Mac gate: VG-205 PageBounds contract remains wired for core + DRV list paths."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED_SNIPPETS = {
    "services/station-service/src/main/java/com/voltgrid/station/application/PageBounds.java": [
        "MAX_PAGE_SIZE = 100",
        "throw new InvalidPageSizeException",
    ],
    "services/station-service/src/main/resources/db/migration/V58__vg205_list_indexes_and_row_versions.sql": [
        "idx_charging_stations_org_id",
        "organization_memberships",
        "row_version",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/infrastructure/persistence/jpa/OrganizationMembershipEntity.java": [
        "@Version",
        "row_version",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/discovery/StationDiscoveryQueryService.java": [
        "PageBounds.requirePageSize(size)",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/history/DriverChargingHistoryQueryService.java": [
        "PageBounds.requirePageSize(size)",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationGraphQlController.java": [
        "PageBounds.requirePageSize(input.size())",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationTransactionGraphQlController.java": [
        "PageBounds.requirePageSize(size)",
    ],
}

FORBIDDEN = {
    "services/station-service/src/main/java/com/voltgrid/station/application/discovery/StationDiscoveryQueryService.java": [
        "Math.min(Math.max(1, size), MAX_PAGE_SIZE)",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/history/DriverChargingHistoryQueryService.java": [
        "Math.min(Math.max(1, size), MAX_PAGE_SIZE)",
    ],
}


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    errors: list[str] = []

    for rel, snippets in REQUIRED_SNIPPETS.items():
        path = root / rel
        if not path.is_file():
            errors.append(f"missing file: {rel}")
            continue
        text = path.read_text(encoding="utf-8")
        for snippet in snippets:
            if snippet not in text:
                errors.append(f"{rel}: missing `{snippet}`")

    for rel, snippets in FORBIDDEN.items():
        path = root / rel
        text = path.read_text(encoding="utf-8")
        for snippet in snippets:
            if snippet in text:
                errors.append(f"{rel}: forbidden silent clamp `{snippet}`")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-205 page-bounds contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-205 PageBounds + V58/@Version + DRV discover/history reject contract OK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
