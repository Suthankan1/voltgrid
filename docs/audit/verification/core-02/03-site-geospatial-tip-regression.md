# CORE-02 — site geospatial tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#19](https://github.com/Suthankan1/voltgrid/issues/19) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #19).

Original cells [#138](https://github.com/Suthankan1/voltgrid/pull/138) / [01-…](01-site-geospatial-foundation.md) and [#254](https://github.com/Suthankan1/voltgrid/pull/254) / [02-…](02-site-geospatial-graphql-update.md). Re-verifies optional nullable geospatial metadata, pair/range validation, unknown-default accessibility, `updateSiteGeospatial` optimistic concurrency, and **gates DISABLED** for licensed map tiles. No fabricated seed coordinates.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f9bd59be5ce7e8dc4f86c1ff125ac493` (`#341`+`#343`+`#357` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema pair/range + UNKNOWN default | Flyway `V28__extend_sites_geospatial_metadata.sql` | `SiteGeospatialMetadataMigrationTests` |
| Validator rejects partial/out-of-range; unknown OK | `SiteGeospatialValidator` | `SiteGeospatialValidatorTests` |
| GraphQL update + optimistic version | `updateSiteGeospatial` + `expectedMetadataVersion` + `SITE_GEOSPATIAL_UPDATED` | `StationGraphQlController` |
| Licensed map tiles DISABLED | `DriverShellStatusView.licensedMapTiles == false` | Static gate |
| No fabricated seed coordinates | V28 comments + create path leaves coords null | Static gate forbids seed `INSERT` of lat/lon in V28 |

## Automated evidence

```bash
python3 tests/infrastructure/verify-core-02-geospatial-contract.py

cd services/station-service
./mvnw -Dtest=SiteGeospatialValidatorTests,SiteGeospatialMetadataMigrationTests,StationGraphQlControllerTests,MultiTenantStationGraphQlTests test
```

## Coordination

- Avoids `#308`, `#315`–`#316`, `#319`, `#321`–`#322`, `#324`, `#326`–`#327`, `#329`, `#334`–`#336`.
- Avoids Worker A late-Accepted / timeout lanes and Worker C ownership / IaC lanes.

## Explicit non-claims

- Host survey import UI / licensed map provider / public marketplace visibility
- Closure of #19 / #64
- Fabricated production coordinates or live map tiles
