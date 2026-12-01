# OPS-06 predictive/anomaly maintenance foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#60](https://github.com/Suthankan1/voltgrid/issues/60).

## Scope

1. Flyway `V12__predictive_maintenance_foundation.sql` — shadow-mode anomaly alerts.
2. `PredictiveMaintenanceService` — rule-based stale/fault alerts + human review.
3. `AutomatedShutdownMode.DISABLED` — no automated equipment shutdown.
4. Operator-web policy mirrors the gate.

Partner/OCPI/payments/`CommercialActivationGate`/`BatterySwapMode` stay disabled.

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=PredictiveMaintenanceServiceTests,PredictiveMaintenanceMigrationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/predictive-maintenance-policy.test.mjs
# pass
```

## Not claimed

- Operator-facing ML predictions
- Automated shutdown
- Closure of #60
