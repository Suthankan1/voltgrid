# OPS-06 — JPA anomaly alert store

- **Refs**: [#60](https://github.com/Suthankan1/voltgrid/issues/60), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #60)
- **Closes residual from**: [01-predictive-maintenance-foundation.md](01-predictive-maintenance-foundation.md) — Flyway V12 existed while runtime used `InMemoryAnomalyAlertStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaAnomalyAlertStore` on `maintenance_anomaly_alerts` |
| In-memory demotion | `InMemoryAnomalyAlertStore` unit-test only |
| Automated shutdown | Remains `AutomatedShutdownMode.DISABLED` / SHADOW mode only |

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=JpaAnomalyAlertStoreIntegrationTests,PredictiveMaintenanceServiceTests,PredictiveMaintenanceMigrationTests test
```

## Not claimed

- ML predictions / automated equipment shutdown; closure of #60/#64
