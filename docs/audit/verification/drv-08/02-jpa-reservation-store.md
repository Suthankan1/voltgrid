# DRV-08 — JPA reservation store

- **Refs**: [#52](https://github.com/Suthankan1/voltgrid/issues/52), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #52)
- **Closes residual from**: [01-reservations-foundation.md](01-reservations-foundation.md) — Flyway V40 existed while runtime used `InMemoryReservationStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaReservationStore` on `reservations` |
| In-memory demotion | `InMemoryReservationStore` unit-test only |
| Charger-confirmed / OCPI | Remains `ChargerConfirmedReservationMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaReservationStoreIntegrationTests,ReservationServiceTests,ReservationMigrationTests test
```

## Not claimed

- Charger-confirmed / OCPI reservation; live booking UI; closure of #52/#64
