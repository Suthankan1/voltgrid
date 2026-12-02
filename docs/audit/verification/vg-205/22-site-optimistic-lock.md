# VG-205 — Site selective optimistic lock

Dated 2026-12-02 (Asia/Colombo). Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen [#7](https://github.com/Suthankan1/voltgrid/issues/7)).

Selective DATA-004 follow-up: `SiteEntity` is mutated in place by GraphQL `updateSiteGeospatial` (load → replace metadata → `save`), so JPA `@Version` is safe. Domain `metadataVersion` / `expectedMetadataVersion` remains the host/operator concurrency signal for geospatial edits; `row_version` covers concurrent Hibernate flushes on the same row. Stations remain excluded (detached rebuild writers). Numbered **22** because open cells claim `19`–`21` (connector / credential / transaction).

## Change

| Item | Delivery |
|---|---|
| Flyway | `V63__site_row_version.sql` → `sites.row_version` |
| Entity | `@Version` on `SiteEntity` |
| Evidence | Testcontainers IT rejects stale concurrent save |

## Tests

```bash
cd services/station-service
./mvnw -Dtest=SiteOptimisticLockIntegrationTests test
```

## Not claimed

- `@Version` on `ChargingStationEntity` / rebuild writers
- Replacing domain `metadataVersion` with JPA version in the GraphQL contract
- Closure of #7 / #64
- Freeze attestation
