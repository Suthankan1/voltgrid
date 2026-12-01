# OPS-04 SLA/reliability analytics foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#53](https://github.com/Suthankan1/voltgrid/issues/53).

## Scope

1. Flyway `V11__sla_reliability_analytics_foundation.sql` — observation windows + metric snapshots.
2. `SlaAnalyticsService` — successful-start, availability, stale-rate, MTTR; zero denom → insufficient.
3. `PublicUptimeClaimMode.DISABLED` — no public uptime/reliability claims.
4. Operator-web `sla-analytics-policy` mirrors the gate.

Partner/OCPI/payments/`CommercialActivationGate` stay disabled.

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=SlaAnalyticsServiceTests,SlaAnalyticsMigrationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/sla-analytics-policy.test.mjs
# pass
```

## Not claimed

- Operator dashboard UI
- Closure of #53
