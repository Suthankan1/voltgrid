# OPS-06 — predictive/anomaly maintenance tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#60](https://github.com/Suthankan1/voltgrid/issues/60) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #60).

Original cells [01-…](01-predictive-maintenance-foundation.md), [02-…](02-jpa-anomaly-alert-store.md), [03-…](03-anomaly-graphql-surface.md). Re-verifies shadow anomaly alerts + human review on tip with **gates DISABLED**: `AutomatedShutdownMode.DISABLED`, `AnomalyAlertMode.SHADOW`, `automatedShutdownAllowed=false`. `CommercialActivationGate` unwired.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f9bd59be5ce7e8dc4f86c1ff125ac493` (`#357` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Automated shutdown hard-DISABLED | `PredictiveMaintenanceService.AUTOMATED_SHUTDOWN_MODE` | Unit + static gate |
| Status gate | `PredictiveMaintenanceStatusView.current` → allowed=false, alertMode=SHADOW | Static gate |
| Shadow-only alerts | Evaluate stale/fault → SHADOW mode | Service tests |
| Human review | `reviewMaintenanceAnomalyAlert` | GraphQL tests |
| Operator policy | `mayAutomateEquipmentShutdown() === false` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-ops-06-predictive-maintenance-contract.py

cd services/operations-service
./mvnw -Dtest=PredictiveMaintenanceServiceTests,PredictiveMaintenanceGraphQlControllerTests,PredictiveMaintenanceMigrationTests test

cd apps/operator-web
node --test tests/predictive-maintenance-policy.test.mjs
```

## Coordination

- Preferred next was CORE-05 connector inventory — no catalogue CORE-05; CORE-03 tip already open as `#340` (avoided).
- Avoids open `#308` `#319` `#321` `#322` `#324` `#327` `#334` `#337`–`#343` `#346` `#347` `#349`–`#364` (incl. `#354`–`#359`/`#361`).
- Skips DRV-07 (Worker B) and OPS-04 (Worker C).
- Distinct from OPS-03 notifications `#361`.

## Explicit non-claims

- Automated equipment shutdown / operator-facing ML predictions
- Maintenance-window scheduling product (not this residual)
- Closure of #60 / #64
- `CommercialActivationGate` (remains unwired; gates DISABLED)
