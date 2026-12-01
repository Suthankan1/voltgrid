# INT-02 — JPA roaming store

- **Refs**: [#46](https://github.com/Suthankan1/voltgrid/issues/46), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #46)
- **Closes residual from**: [01-roaming-settlement-foundation.md](01-roaming-settlement-foundation.md) — Flyway V55 existed while runtime used `InMemoryRoamingStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaRoamingStore` on `roaming_cdr_reconcile_records` |
| In-memory demotion | `InMemoryRoamingStore` unit-test only |
| Live gate | Remains `RoamingSettlementMode.DISABLED` (+ `RoamingExportMode.DISABLED`) |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaRoamingStoreIntegrationTests,RoamingSettlementServiceTests,RoamingMigrationTests test
```

## Not claimed

- Live partner settlement/export; closure of #64
