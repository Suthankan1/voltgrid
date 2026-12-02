# DRV-07 Verification

Verification evidence for **DRV-07: Route planner** ([Issue #55](https://github.com/Suthankan1/voltgrid/issues/55)).

## Reports

- [01-route-planner-foundation.md](01-route-planner-foundation.md) — Consent/compatibility gated synthetic plans; `LicensedRoutingProviderMode.DISABLED`.
- [02-jpa-route-planner-store.md](02-jpa-route-planner-store.md) — Durable JPA store on V44; provider remains DISABLED.
- [03-route-planner-graphql-surface.md](03-route-planner-graphql-surface.md) — GraphQL status/`planRoute`; SoC/availability never guaranteed.
- [04-route-planner-tip-regression.md](04-route-planner-tip-regression.md) — Tip re-verification; licensed provider remains DISABLED.
- [05-driver-route-planner-ui.md](05-driver-route-planner-ui.md) — Driver `/route` chrome over `routePlannerStatus` / `routePlan`; SoC/availability guarantees stay false.
