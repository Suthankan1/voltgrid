# DRV-07 — route planner tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#55](https://github.com/Suthankan1/voltgrid/issues/55) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #55).

Original cells [01-…](01-route-planner-foundation.md), [02-…](02-jpa-route-planner-store.md), [03-…](03-route-planner-graphql-surface.md). Re-verifies consent/compatibility gated synthetic plans and **gates DISABLED** (`LicensedRoutingProviderMode.DISABLED`; arrival SoC / charger availability never guaranteed). No live routing provider.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f9bd59be5ce7e8dc4f86c1ff125ac493` (`#341`+`#343`+`#357` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema route plans | Flyway `V44__route_planner_foundation.sql` | Migration tests |
| Provider DISABLED | `RoutePlannerService.PROVIDER_MODE` | Unit + GraphQL |
| Synthetic plans only | `planRoute` while DISABLED | Service + GraphQL |
| SoC/availability not guaranteed | Status view hard-codes false | GraphQL asserts |
| Driver policy mirror | `route-planner-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-drv-07-route-planner-contract.py

cd services/station-service
./mvnw -Dtest=RoutePlannerServiceTests,RoutePlannerMigrationTests,RoutePlannerGraphQlControllerTests,JpaRoutePlannerStoreIntegrationTests test

cd apps/driver-web
node --test tests/route-planner-policy.test.mjs
```

## Coordination

- Avoids open PRs including ADM-04 (`#364`) / OPS-04 Worker C lanes and `#308`, `#319`–`#322`, `#324`, `#327`, `#334`, `#337`–`#340`, `#342`, `#346`–`#347`, `#349`–`#356`, `#358`–`#363`.

## Explicit non-claims

- Licensed map/routing provider integration
- Guaranteed arrival SoC or charger availability
- Closure of #55 / #64
