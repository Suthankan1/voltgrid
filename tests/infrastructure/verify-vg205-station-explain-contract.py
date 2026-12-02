"""Mac gate: VG-205 Station list EXPLAIN residual stays wired to V58 indexes."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V58__vg205_list_indexes_and_row_versions.sql": [
        "idx_charging_stations_org_id",
        "idx_sites_organization_id",
        "idx_org_memberships_org_id",
        "idx_charging_transactions_started",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/Vg205StationListExplainPlanIntegrationTests.java": [
        "class Vg205StationListExplainPlanIntegrationTests",
        "EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT)",
        "idx_charging_stations_org_id",
        "idx_sites_organization_id",
        "idx_org_memberships_org_id",
        "idx_charging_transactions_started",
    ],
    "docs/audit/verification/vg-205/14-station-list-explain-plans.md": [
        "Tip SHA",
        "Vg205StationListExplainPlanIntegrationTests",
        "idx_charging_stations_org_id",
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

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-205 station EXPLAIN contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-205 station list EXPLAIN contract OK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
