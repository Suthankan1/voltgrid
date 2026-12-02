# ENR-01 load management — tip regression

Dated 2026-12-02 (Asia/Colombo). Product foundation residual for [#57](https://github.com/Suthankan1/voltgrid/issues/57) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #57).

Tip-refreshes [01-load-management-foundation.md](01-load-management-foundation.md), [02-jpa-load-management-store.md](02-jpa-load-management-store.md), and [03-load-management-graphql-surface.md](03-load-management-graphql-surface.md) on current `main`: Flyway V43 + `JpaLoadManagementStore` remain the durable path, GraphQL status/import-limit/allocations/remaining + publish/allocate stay `ORG_READ` / `ORG_MANAGE`-gated, and `DynamicLoadControlMode.DISABLED` continues to block live remote `SetChargingProfile`. **no live grid dispatch or V2G claims.** Partner/OCPI/payment/`CommercialActivationGate`/`PublicUptimeClaimMode` remain **DISABLED**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `07751620` (post `#348` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Load schema | Flyway `V43__site_load_management_foundation.sql` | site import limits + static EVSE allocations |
| Durable store | `JpaLoadManagementStore` | `JpaLoadManagementStoreIntegrationTests` |
| Service | `LoadManagementService` — publish/allocate/remaining; dynamic DISABLED | `LoadManagementServiceTests` |
| GraphQL surface | `loadManagementStatus` / import limit / allocations / remaining + publish/allocate | `LoadManagementGraphQlController` + schema |
| Operator policy mirror | `load-management-policy` dynamic DISABLED | `load-management-policy.test.mjs` |
| Live / grid / V2G | Stay DISABLED — no live remote profile, live grid, or V2G activation | Explicit non-claim |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=LoadManagementServiceTests,JpaLoadManagementStoreIntegrationTests,LoadManagementGraphQlControllerTests,LoadManagementMigrationTests test

cd ../../apps/operator-web
node --test tests/load-management-policy.test.mjs

python3 tests/infrastructure/verify-enr01-load-management-contract.py
```

## Coordination

- Avoids Worker A DRV-04 (`#353`) / DRV-05 (`#357`) and Worker B PAY-02 (`#354`).
- Avoids open INT-03 (`#355`), DRV-06 (`#356`), FLT (`#351`/`#352`).

## Not claimed

- Closure of [#57](https://github.com/Suthankan1/voltgrid/issues/57) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Live dynamic load control / remote `SetChargingProfile` on hardware
- Live grid dispatch, V2G, or electrical partner sign-off
- Partner/OCPI/payment/`CommercialActivationGate` enablement
