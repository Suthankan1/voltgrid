# VG-205 — Station database-side list bounds

- **Issue**: [#7](https://github.com/Suthankan1/voltgrid/issues/7)
- **Branch**: `remediation/vg-205-station-db-side-list-bounds`

## Change

`stations` GraphQL listing no longer loads every organization station into memory before slicing.

- `ChargingStationJpaRepository.findByOrganizationIdOrderByIdAsc(..., Pageable)` applies tenant filter, stable `id` order and limit/offset in PostgreSQL.
- `JpaStationReader.findByIdAndOrganizationId` uses a store-level predicate.
- Unpaginated requests still cap at `MAX_UNPAGINATED_LIMIT` (500) via a bounded page request.

## Tests

- `GraphQlBoundedDataAccessIntegrationTests.shouldReturnBoundedPaginatedStations`
- `GraphQlBoundedDataAccessIntegrationTests.pagesStationsWithStableOrganizationScopedOrderingFromTheDatabase`
- `GraphQlBoundedDataAccessIntegrationTests.shouldEnforceMaxUnpaginatedLimitWhenPaginationOmitted`

## Not claimed

- Alias/depth/complexity parity with Operations for every Station document.
- Transaction/network list DB-side bounds — continued in [06-transaction-database-side-list-bounds.md](06-transaction-database-side-list-bounds.md).
- Restore/replay application scenarios and retention activation.
