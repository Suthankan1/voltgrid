# DRV-07 — Route planner GraphQL surface

- **Refs**: [#55](https://github.com/Suthankan1/voltgrid/issues/55), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #55)
- **Builds on**: [02-jpa-route-planner-store.md](02-jpa-route-planner-store.md)

## Change

| Item | Delivery |
|---|---|
| Status gate | `routePlannerStatus` — provider DISABLED; SoC/availability guarantees false |
| Read | `routePlan` ownership-scoped to authenticated driver |
| Mutation | `planRoute` — synthetic plan only while provider DISABLED |
| Auth | `SESSION_READ` / `DRIVER_COMMAND` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=RoutePlannerGraphQlControllerTests,RoutePlannerServiceTests test
```

## Not claimed

- Licensed routing/map provider enablement
- Guaranteed arrival SoC or charger availability

Tip regression: [04-route-planner-tip-regression.md](04-route-planner-tip-regression.md).
- Closure of #55 / #64
