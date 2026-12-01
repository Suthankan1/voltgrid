# OPS-04 SLA analytics GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#53](https://github.com/Suthankan1/voltgrid/issues/53) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Queries `slaAnalyticsStatus`, `slaObservationWindow`, and `slaMetrics`.
2. Mutations `openSlaObservationWindow`, `computeSlaRatioMetric`, and `computeSlaMttr`.
3. `PublicUptimeClaimMode` stays DISABLED; `publicUptimeClaimAllowed` always false; zero denominator stays insufficient (never 100%).
4. Tenant-scoped via active organization context.

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=SlaAnalyticsGraphQlControllerTests,SlaAnalyticsServiceTests test
# BUILD SUCCESS
```

## Not claimed

- Operator dashboard UI / Trust Layer public uptime
- Closure of #53 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
