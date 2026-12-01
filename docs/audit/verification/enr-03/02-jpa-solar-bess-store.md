# ENR-03 — JPA solar/BESS store

- **Refs**: [#62](https://github.com/Suthankan1/voltgrid/issues/62), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #62)
- **Closes residual from**: [01-solar-bess-foundation.md](01-solar-bess-foundation.md) — Flyway V48 existed while runtime used `InMemorySolarBessStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaSolarBessStore` on `site_solar_bess_snapshots` / `solar_bess_optimization_plans` |
| In-memory demotion | `InMemorySolarBessStore` unit-test only |
| Live gate | Remains `SolarBessDispatchMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaSolarBessStoreIntegrationTests,SolarBessServiceTests,SolarBessMigrationTests test
```

## Not claimed

- Live inverter/partner dispatch; closure of #64
