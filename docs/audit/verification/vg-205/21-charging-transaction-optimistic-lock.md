# VG-205 — Charging transaction selective optimistic lock

Dated 2026-12-02 (Asia/Colombo). Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen [#7](https://github.com/Suthankan1/voltgrid/issues/7)).

Selective DATA-004 follow-up after membership / AUTH token / connector / credential `@Version` cells. `JpaStationTransactionWriter.save` now loads the managed row and `applyLifecycle`s before flush, so JPA `@Version` is safe. Stations remain excluded (detached rebuild writers). Numbered **21** because open `#408`/`#435` use `19-…`/`20-…`.

## Change

| Item | Delivery |
|---|---|
| Flyway | `V62__charging_transaction_row_version.sql` → `charging_transactions.row_version` |
| Entity | `@Version` + `applyLifecycle` on `ChargingTransactionEntity` |
| Writer | Managed-load save (no detached rebuild) |
| Evidence | Testcontainers IT rejects stale concurrent save; historical SNAPSHOT strips `row_version` |

## Tests

```bash
cd services/station-service
./mvnw -Dtest=ChargingTransactionOptimisticLockIntegrationTests,HistoricalStationMigrationTests test
```

## Not claimed

- `@Version` on `ChargingStationEntity` (rebuild writers)
- Closure of #7 / #64
- Freeze attestation
