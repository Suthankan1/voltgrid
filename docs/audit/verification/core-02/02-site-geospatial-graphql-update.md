# CORE-02 site geospatial GraphQL update

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#19](https://github.com/Suthankan1/voltgrid/issues/19) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Mutation `updateSiteGeospatial(input)` — validates paired lat/lng via `SiteGeospatialValidator`.
2. Unknown remains unknown (both null clears coordinates/source/verifiedAt).
3. Optimistic concurrency with `expectedMetadataVersion`; increments `metadataVersion` on success.
4. Authorization via tenant `SITE_MANAGE`; audited as `SITE_GEOSPATIAL_UPDATED`.
5. No fabricated coordinates; licensed map provider remains DISABLED.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=SiteGeospatialValidatorTests,MultiTenantStationGraphQlTests,StationGraphQlControllerTests test
# BUILD SUCCESS
```

## Not claimed

- Host survey import UI / licensed map tiles
- Public marketplace visibility policy
- Closure of #19 / #64

Tip regression: [03-site-geospatial-tip-regression.md](03-site-geospatial-tip-regression.md).
