# DRV-03 — JPA driver vehicle store

- **Refs**: [#40](https://github.com/Suthankan1/voltgrid/issues/40), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #40)
- **Closes residual from**: [01-vehicle-profile-foundation.md](01-vehicle-profile-foundation.md) — Flyway V36 existed while runtime used `InMemoryDriverVehicleStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaDriverVehicleStore` on `driver_vehicles` |
| In-memory demotion | `InMemoryDriverVehicleStore` unit-test only |
| Catalogue gate | Remains `VehicleCatalogueMode.UNVERIFIED_ONLY` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaDriverVehicleStoreIntegrationTests,DriverVehicleServiceTests,DriverVehicleProfileMigrationTests test
```

## Not claimed

- Verified catalogue promotion; closure of #40/#64
