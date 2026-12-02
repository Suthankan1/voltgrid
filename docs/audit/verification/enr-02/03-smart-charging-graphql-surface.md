# ENR-02 — Smart charging GraphQL surface

- **Refs**: [#58](https://github.com/Suthankan1/voltgrid/issues/58), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #58)
- **Builds on**: [02-jpa-smart-charging-store.md](02-jpa-smart-charging-store.md)

## Change

| Item | Delivery |
|---|---|
| Status query | `smartChargingStatus` — `dispatchMode=DISABLED` |
| Reads | `smartChargingSchedule`, `smartChargingSchedulesBySite` |
| Mutations | `planSmartChargingSchedule`, `overrideSmartChargingSchedule` |
| Gate | Live SetChargingProfile stays DISABLED; readiness never guaranteed |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=SmartChargingGraphQlControllerTests test
```

## Not claimed

- Live profile dispatch; readiness guarantees; closure of #64

Tip regression: [04-smart-charging-tip-regression.md](04-smart-charging-tip-regression.md).
