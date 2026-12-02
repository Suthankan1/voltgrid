"""Mac gate: CORE-02 geospatial metadata stays optional; map tiles DISABLED."""
from __future__ import annotations

import re
import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V28__extend_sites_geospatial_metadata.sql": [
        "ADD COLUMN latitude NUMERIC(9, 6)",
        "ADD COLUMN longitude NUMERIC(9, 6)",
        "chk_sites_coordinates_pair",
        "accessibility_status VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN'",
        "do not invent coordinates",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/site/SiteGeospatialValidator.java": [
        "class SiteGeospatialValidator",
        "latitude and longitude must both be present or both unknown",
        "latitude out of range [-90, 90]",
        "longitude out of range [-180, 180]",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/site/SiteGeospatialCoordinates.java": [
        "isUnknown()",
        "latitude == null && longitude == null",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationGraphQlController.java": [
        "public SiteEntity updateSiteGeospatial(",
        "expectedMetadataVersion()",
        "SITE_GEOSPATIAL_UPDATED",
        "siteGeospatialValidator.validate",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "updateSiteGeospatial(input: UpdateSiteGeospatialInput!): Site!",
        "no fabricated coordinates",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/DriverShellStatusView.java": [
        "boolean licensedMapTiles",
        "false,",  # liveRemoteStartStop
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/site/SiteGeospatialValidatorTests.java": [
        "class SiteGeospatialValidatorTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/SiteGeospatialMetadataMigrationTests.java": [
        "class SiteGeospatialMetadataMigrationTests",
    ],
    "docs/audit/verification/core-02/01-site-geospatial-foundation.md": [
        "SiteGeospatialValidator",
        "V28__extend_sites_geospatial_metadata.sql",
    ],
    "docs/audit/verification/core-02/02-site-geospatial-graphql-update.md": [
        "updateSiteGeospatial",
        "licensed map provider remains DISABLED",
    ],
    "apps/operator-web/src/lib/geospatial-policy.ts": [
        "MAP_PROVIDER_MODE",
        "mayRenderLicensedMapTiles",
        "interpretGeospatialGate",
        "validateCoordinatePair",
        "licensedMapTiles: false",
    ],
    "apps/operator-web/src/lib/geospatial-api.ts": [
        "getSiteGeospatialSnapshot",
        "driverShellStatus",
        "licensedMapTiles",
    ],
    "apps/operator-web/src/lib/geospatial-model.ts": [
        "buildGeospatialModel",
        "mapTilesHonest",
    ],
    "apps/operator-web/src/components/sites/geospatial-view.tsx": [
        "licensedMapTiles",
        "Site geospatial",
    ],
    "apps/operator-web/src/app/(operator)/admin/site-geospatial/page.tsx": [
        "getSiteGeospatialSnapshot",
        "GeospatialView",
    ],
    "apps/operator-web/tests/geospatial-policy.test.mjs": [
        "geospatial gates refuse map-tile and commercial echoes",
        "coordinate pairs require both known or both unknown",
    ],
    "docs/audit/verification/core-02/05-operator-site-geospatial-ui.md": [
        "licensed map tiles stay DISABLED",
        "/admin/site-geospatial",
    ],
    "docs/audit/verification/core-02/03-site-geospatial-tip-regression.md": [
        "Tip SHA",
        "licensedMapTiles",
    ],
}

SEED_INSERT_RE = re.compile(
    r"INSERT\s+INTO\s+sites[\s\S]{0,400}latitude",
    re.I,
)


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

    v28 = (
        root
        / "services/station-service/src/main/resources/db/migration/V28__extend_sites_geospatial_metadata.sql"
    ).read_text(encoding="utf-8")
    if SEED_INSERT_RE.search(v28):
        errors.append("V28 must not seed fabricated site latitude/longitude")

    shell = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/DriverShellStatusView.java"
    ).read_text(encoding="utf-8")
    # current() returns seven falses then true for shellRoutesDocumented
    if "return new DriverShellStatusView(\n                false,\n                false,\n                false," not in shell:
        errors.append("DriverShellStatusView.current must keep licensedMapTiles false (gates DISABLED)")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"CORE-02 geospatial contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("CORE-02 geospatial tip contract OK (unknown-default; map tiles DISABLED).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
