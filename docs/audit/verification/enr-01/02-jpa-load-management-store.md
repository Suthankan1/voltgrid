# ENR-01 — JPA load management store

- **Refs**: [#57](https://github.com/Suthankan1/voltgrid/issues/57), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #57)
- **Closes residual from**: [01-load-management-foundation.md](01-load-management-foundation.md) — Flyway V43 existed while runtime used `InMemoryLoadManagementStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaLoadManagementStore` on `site_import_limits` / `site_static_load_allocations` |
| In-memory demotion | `InMemoryLoadManagementStore` unit-test only |
| Live gate | Remains `DynamicLoadControlMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaLoadManagementStoreIntegrationTests,LoadManagementServiceTests,LoadManagementMigrationTests test
```

## Not claimed

- Dynamic remote SetChargingProfile; closure of #64
