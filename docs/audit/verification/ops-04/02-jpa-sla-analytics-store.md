# OPS-04 — JPA SLA analytics store

- **Refs**: [#53](https://github.com/Suthankan1/voltgrid/issues/53), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #53)
- **Closes residual from**: [01-sla-analytics-foundation.md](01-sla-analytics-foundation.md) — Flyway V11 existed while runtime used `InMemorySlaAnalyticsStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaSlaAnalyticsStore` on `sla_observation_windows` / `sla_metric_snapshots` |
| In-memory demotion | `InMemorySlaAnalyticsStore` unit-test only |
| Public uptime claims | Remains `PublicUptimeClaimMode.DISABLED` |

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=JpaSlaAnalyticsStoreIntegrationTests,SlaAnalyticsServiceTests,SlaAnalyticsMigrationTests test
```

## Not claimed

- Operator dashboard UI; closure of #53/#64
