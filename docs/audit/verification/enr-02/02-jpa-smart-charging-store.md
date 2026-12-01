# ENR-02 — JPA smart charging store

- **Refs**: [#58](https://github.com/Suthankan1/voltgrid/issues/58), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #58)
- **Closes residual from**: [01-smart-charging-foundation.md](01-smart-charging-foundation.md) — Flyway V46 existed while runtime used `InMemorySmartChargingStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaSmartChargingStore` on `smart_charging_schedules` |
| In-memory demotion | `InMemorySmartChargingStore` unit-test only |
| Live gate | Remains `SmartChargingDispatchMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaSmartChargingStoreIntegrationTests,SmartChargingServiceTests,SmartChargingMigrationTests test
```

## Not claimed

- Live SetChargingProfile dispatch; readiness guarantees; closure of #64
