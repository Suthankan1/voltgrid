# FLT-01 — JPA fleet store

- **Refs**: [#41](https://github.com/Suthankan1/voltgrid/issues/41), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #41)
- **Closes residual from**: [01-fleet-depot-foundation.md](01-fleet-depot-foundation.md) — Flyway V37 existed while runtime used `InMemoryFleetStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaFleetStore` on `fleets` + `fleet_vehicle_assignments` |
| In-memory demotion | `InMemoryFleetStore` unit-test only |
| Finance gate | Remains `FleetFinanceViewMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaFleetStoreIntegrationTests,FleetPortalServiceTests,FleetDepotMigrationTests test
```

## Not claimed

- Depot/membership JPA surfaces; corporate billing; closure of #41/#64
