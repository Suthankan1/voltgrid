# ADM-05 — JPA settlement store

- **Refs**: [#47](https://github.com/Suthankan1/voltgrid/issues/47), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #47)
- **Closes residual from**: [01-settlement-export-foundation.md](01-settlement-export-foundation.md) — Flyway V39 existed while runtime used `InMemorySettlementStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaSettlementStore` on `settlement_period_snapshots` + `settlement_export_jobs` |
| In-memory demotion | `InMemorySettlementStore` unit-test only |
| CSV body | Ephemeral (not in V39 schema); `content_sha256` persisted |
| Roaming gate | Remains `RoamingExportMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaSettlementStoreIntegrationTests,SettlementExportServiceTests,SettlementExportMigrationTests test
```

## Not claimed

- Roaming partner export; invented revenue; closure of #64
