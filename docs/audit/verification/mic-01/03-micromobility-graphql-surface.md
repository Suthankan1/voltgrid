# MIC-01 — Micromobility GraphQL surface

- **Refs**: [#59](https://github.com/Suthankan1/voltgrid/issues/59), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #59)
- **Builds on**: [02-jpa-micromobility-store.md](02-jpa-micromobility-store.md)

## Change

| Item | Delivery |
|---|---|
| Status query | `micromobilityStatus` — `batterySwapMode=DISABLED` |
| Reads | `micromobilityVehicleProfile`, `micromobilityEvseCapabilities`, `micromobilityCompatibility` |
| Mutations | `registerMicromobilityVehicleProfile`, `registerMicromobilityEvseCapability` |
| Gate | Battery swap stays DISABLED |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=MicromobilityGraphQlControllerTests test
```

## Not claimed

- Battery swap activation; closure of #64
