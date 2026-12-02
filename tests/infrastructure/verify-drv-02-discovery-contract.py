"""Mac gate: DRV-02 discovery — MapProviderMode DISABLED; no invented free capacity."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/domain/discovery/MapProviderMode.java": [
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/discovery/StationDiscoveryQueryService.java": [
        "MAP_PROVIDER_MODE = MapProviderMode.DISABLED",
        "Licensed map tiles stay DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationGraphQlController.java": [
        "discoverSites",
        "discoveryQueryService.mapProviderMode().name()",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "discoverSites(input: DiscoverSitesInput!): DiscoveredSitePage!",
        "Licensed map tiles stay DISABLED (mapProviderMode)",
        "mapProviderMode: String!",
    ],
    "apps/driver-web/src/lib/discovery-list-policy.ts": [
        'DISABLED: "DISABLED"',
        "mayRenderLicensedMapTiles",
        "licensed map tiles stay DISABLED",
    ],
    "apps/driver-web/tests/discovery-list-policy.test.mjs": [
        'currentMapProviderMode(), "DISABLED"',
        'mayRenderLicensedMapTiles("DISABLED"), false',
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/discovery/StationDiscoveryQueryServiceTests.java": [
        "class StationDiscoveryQueryServiceTests",
    ],
    "docs/audit/verification/drv-02/01-discovery-api-foundation.md": [
        "MapProviderMode.DISABLED",
    ],
    "docs/audit/verification/drv-02/02-discovery-graphql-surface.md": [
        "`mapProviderMode` always reports `DISABLED`",
    ],
    "docs/audit/verification/drv-02/04-discovery-tip-regression.md": [
        "Tip SHA",
        "MapProviderMode.DISABLED",
        "CommercialActivationGate",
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

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/discovery/StationDiscoveryQueryService.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in service:
        errors.append("StationDiscoveryQueryService must not wire CommercialActivationGate")

    if "MAP_PROVIDER_MODE = MapProviderMode.DISABLED" not in service:
        errors.append("MAP_PROVIDER_MODE must stay DISABLED")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"DRV-02 discovery contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "DRV-02 discovery tip contract OK "
        "(MapProviderMode DISABLED; list discovery without licensed tiles)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
