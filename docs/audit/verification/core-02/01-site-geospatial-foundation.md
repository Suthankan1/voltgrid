# CORE-02 site geospatial foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#19](https://github.com/Suthankan1/voltgrid/issues/19).

## Scope

1. Flyway `V28__extend_sites_geospatial_metadata.sql` — nullable lat/lon (paired), provenance, timezone, entrance, amenities JSON, accessibility status default `UNKNOWN`, metadata version.
2. `SiteGeospatialValidator` rejects partial/out-of-range coordinates; unknown (both null) is valid.
3. GraphQL `Site` exposes optional read fields; create path still leaves coordinates unknown.
4. New sites default to unknown coordinates / `UNKNOWN` accessibility; no fabricated seed coordinates.

Commercial activation stays counsel-gated; this slice does not wire activation.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=SiteGeospatialValidatorTests,SiteGeospatialMetadataMigrationTests test
# BUILD SUCCESS
```

## Not claimed

- Host survey import, licensed map provider, public map visibility policy
- Operator UI for editing geospatial fields
- Closure of #19
