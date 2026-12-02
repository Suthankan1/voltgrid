# OPS-06 predictive/anomaly GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#60](https://github.com/Suthankan1/voltgrid/issues/60) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Queries `predictiveMaintenanceStatus`, `maintenanceAnomalyAlerts`, and `maintenanceAnomalyAlert`.
2. Mutations `evaluateStaleTelemetryAnomaly`, `evaluateRepeatedFaultAnomaly`, and `reviewMaintenanceAnomalyAlert`.
3. `AutomatedShutdownMode` stays DISABLED; alerts remain SHADOW; `automatedShutdownAllowed` always false.
4. Tenant-scoped via active organization context.

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=PredictiveMaintenanceGraphQlControllerTests,PredictiveMaintenanceServiceTests test
# BUILD SUCCESS
```

## Not claimed

- Operator ML predictions / automated equipment shutdown
- Closure of #60 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement

Tip regression: [04-predictive-maintenance-tip-regression.md](04-predictive-maintenance-tip-regression.md).
