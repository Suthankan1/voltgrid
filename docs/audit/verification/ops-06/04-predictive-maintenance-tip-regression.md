# OPS-06 — predictive maintenance tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#60](https://github.com/Suthankan1/voltgrid/issues/60) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #60).

Original cells [01-…](01-predictive-maintenance-foundation.md), [02-…](02-jpa-anomaly-alert-store.md), [03-…](03-anomaly-graphql-surface.md). Re-verifies shadow-mode anomaly alerts and **gates DISABLED** (`AutomatedShutdownMode.DISABLED`; alerts remain `SHADOW`; `automatedShutdownAllowed=false`). No automated equipment shutdown / operator-facing ML predictions.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f9bd59be5ce7e8dc4f86c1ff125ac493` (`#341`+`#343`+`#357` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema anomaly alerts | Flyway `V12__predictive_maintenance_foundation.sql` | Migration tests |
| Automated shutdown DISABLED | `PredictiveMaintenanceService.AUTOMATED_SHUTDOWN_MODE` | Unit + GraphQL |
| Shadow alerts only | `AnomalyAlertMode.SHADOW` | Service + GraphQL |
| No shutdown actuation | Status/alert views hard-code `automatedShutdownAllowed=false` | GraphQL asserts |
| Operator policy mirror | `predictive-maintenance-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-ops-06-predictive-maintenance-contract.py

cd services/operations-service
./mvnw -Dtest=PredictiveMaintenanceServiceTests,PredictiveMaintenanceMigrationTests,PredictiveMaintenanceGraphQlControllerTests,JpaAnomalyAlertStoreIntegrationTests test

cd apps/operator-web
node --test tests/predictive-maintenance-policy.test.mjs
```

## Coordination

- Avoids open PRs including CORE-05 (Worker A) / OPS-04 (Worker C) lanes and `#308`, `#319`–`#322`, `#324`, `#327`, `#334`, `#337`–`#340`, `#342`, `#346`–`#347`, `#349`–`#356`, `#358`–`#365`.

## Explicit non-claims

- Operator-facing ML predictions
- Automated equipment shutdown
- Closure of #60 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
