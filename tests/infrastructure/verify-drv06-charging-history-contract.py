"""Mac gate: DRV-06 charging history stays export-DISABLED with hard page bounds.

Static checks only — oversized pages must reject (no silent clamp); no export/payment claims.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V33__driver_session_ownership_foundation.sql": [
        "driver_session_ownership",
        "organization_id",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/PageBounds.java": [
        "MAX_PAGE_SIZE = 100",
        "throw new InvalidPageSizeException",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/history/DriverChargingHistoryQueryService.java": [
        "EXPORT_MODE = DriverHistoryExportMode.DISABLED",
        "PageBounds.requirePageSize(size)",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationTransactionGraphQlController.java": [
        "public DriverChargingHistoryPageView driverChargingHistory(",
        "PageBounds.requirePageSize",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "driverChargingHistory(",
        "DRV-06 ownership-scoped charging history. Export stays DISABLED.",
    ],
    "apps/driver-web/src/lib/driver-history-policy.ts": [
        'DISABLED: "DISABLED"',
        "mayExportHistory",
        "interpretDriverHistoryPage",
        "refusing suspicious export/paid-invoice claims while gates stay DISABLED",
    ],
    "apps/driver-web/tests/driver-history-policy.test.mjs": [
        "interpretDriverHistoryPage",
        "DISABLED",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/history/DriverChargingHistoryQueryServiceTests.java": [
        "class DriverChargingHistoryQueryServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/history/DriverChargingHistoryCatalogServiceTests.java": [
        "class DriverChargingHistoryCatalogServiceTests",
    ],
    "docs/audit/verification/drv-06/01-charging-history-foundation.md": [
        "export DISABLED",
    ],
    "docs/audit/verification/drv-06/02-charging-history-graphql-surface.md": [
        "driverChargingHistory",
        "DISABLED",
    ],
    "docs/audit/verification/drv-06/03-charging-history-page-bounds-tip-regression.md": [
        "Tip SHA",
        "22d55332",
        "PageBounds.requirePageSize",
        "DISABLED",
        "beyond-page-bounds",
    ],
}

FORBIDDEN = {
    "services/station-service/src/main/java/com/voltgrid/station/application/history/DriverChargingHistoryQueryService.java": [
        "Math.min(Math.max(1, size), MAX_PAGE_SIZE)",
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

    for rel, snippets in FORBIDDEN.items():
        path = root / rel
        if not path.is_file():
            errors.append(f"missing file: {rel}")
            continue
        text = path.read_text(encoding="utf-8")
        for snippet in snippets:
            if snippet in text:
                errors.append(f"{rel}: forbidden silent clamp `{snippet}`")

    readme = root / "docs/audit/verification/drv-06/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        if "03-charging-history-page-bounds-tip-regression.md" not in text:
            errors.append("drv-06/README.md: missing link to 03-charging-history-page-bounds-tip-regression.md")
    else:
        errors.append("missing drv-06/README.md")

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/history/DriverChargingHistoryQueryService.java"
    )
    if service.is_file():
        text = service.read_text(encoding="utf-8")
        if "EXPORT_MODE = DriverHistoryExportMode.ENABLED" in text:
            errors.append("DriverChargingHistoryQueryService: export must stay DISABLED")

    policy = root / "apps/driver-web/src/lib/driver-history-policy.ts"
    if policy.is_file():
        text = policy.read_text(encoding="utf-8")
        export_fn = text.find("mayExportHistory")
        if export_fn >= 0 and "return true" in text[export_fn : export_fn + 160]:
            errors.append("driver-history-policy.mayExportHistory must remain false while DISABLED")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"DRV-06 charging history contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("DRV-06 ownership history + PageBounds.reject oversized anchors present.")
    print("Export stays DISABLED; no silent page-size clamp beyond bounds.")
    print("Still not claimed: privacy export, driver PWA chrome, #33 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
