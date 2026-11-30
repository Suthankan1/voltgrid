# VG-205 — Transaction database-side list bounds

- **Issue**: [#7](https://github.com/Suthankan1/voltgrid/issues/7)
- **Branch**: `remediation/vg-205-transaction-db-side-bounds`
- **Preserves**: #116 station list DB bounds

## Change

Station transaction GraphQL lists no longer load unbounded collections then slice in memory.

| Field | Behavior |
| --- | --- |
| `transactions` | `StationTransactionQueryService.findPage` with tenant filter |
| `stationTransactions` | DB page filtered by station (+ org) |
| `networkTransactions` | Sequential DB pages via `NetworkTransactionQueryService.findPage` up to 500 |
| `transactionMeterSamples` | `Pageable` on `TransactionMeterSampleJpaRepository` |
| `networkTransactionPage` | Already DB-paged (unchanged) |

Unpaginated requests still cap at 500. Explicit page size remains max 100.

## Tests

- `GraphQlBoundedDataAccessIntegrationTests.pagesOrganizationTransactionsAndStationTransactionsFromTheDatabase`
- `GraphQlBoundedDataAccessIntegrationTests.pagesMeterSamplesFromTheDatabase`
- Updated `StationTransactionGlobalQueryTests` / `StationTransactionGraphQlControllerTests` stubs

## Not claimed

- Command history / membership list DB bounds.
- GraphQL depth/alias/complexity parity with Operations.
- Restore/replay drills and retention activation (#18).
- Closure of #7.
