# DRV-07 — JPA route planner store

- **Refs**: [#55](https://github.com/Suthankan1/voltgrid/issues/55), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #55)
- **Closes residual from**: [01-route-planner-foundation.md](01-route-planner-foundation.md) — Flyway V44 existed while runtime used `InMemoryRoutePlannerStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaRoutePlannerStore` on `route_plan_requests` + `route_plan_stops` |
| In-memory demotion | `InMemoryRoutePlannerStore` unit-test only |
| Provider gate | Remains `LicensedRoutingProviderMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaRoutePlannerStoreIntegrationTests,RoutePlannerServiceTests,RoutePlannerMigrationTests test
```

## Not claimed

- Licensed routing provider; SoC guarantees; closure of #55/#64
