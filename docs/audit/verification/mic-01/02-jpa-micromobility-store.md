# MIC-01 — JPA micromobility store

- **Refs**: [#59](https://github.com/Suthankan1/voltgrid/issues/59), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #59)
- **Closes residual from**: [01-micromobility-foundation.md](01-micromobility-foundation.md) — Flyway V47 existed while runtime used `InMemoryMicromobilityStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaMicromobilityStore` on `micromobility_vehicle_profiles` / `micromobility_evse_capabilities` |
| In-memory demotion | `InMemoryMicromobilityStore` unit-test only |
| Live gate | Remains `BatterySwapMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaMicromobilityStoreIntegrationTests,MicromobilityServiceTests,MicromobilityMigrationTests test
```

## Not claimed

- Battery swap activation; closure of #64
