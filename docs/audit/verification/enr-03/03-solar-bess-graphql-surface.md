# ENR-03 — Solar/BESS GraphQL surface

- **Refs**: [#60](https://github.com/Suthankan1/voltgrid/issues/60), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #60)
- **Builds on**: [02-jpa-solar-bess-store.md](02-jpa-solar-bess-store.md)

## Change

| Item | Delivery |
|---|---|
| Status query | `solarBessStatus` — `dispatchMode=DISABLED` |
| Reads | `siteSolarBessSnapshot`, `latestSiteSolarBessSnapshot`, `solarBessActivePlans` |
| Mutations | `ingestSolarBessTelemetry`, `planSolarBessOptimization` |
| Gate | Live inverter dispatch stays DISABLED |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=SolarBessGraphQlControllerTests test
```

## Not claimed

- Live inverter dispatch; closure of #64

Tip regression: [04-solar-bess-tip-regression.md](04-solar-bess-tip-regression.md).
