# OPS-04 SLA analytics — tip regression

Dated 2026-12-02 (Asia/Colombo). Product foundation residual for [#53](https://github.com/Suthankan1/voltgrid/issues/53) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #53).

Tip-refreshes [01-sla-analytics-foundation.md](01-sla-analytics-foundation.md), [02-jpa-sla-analytics-store.md](02-jpa-sla-analytics-store.md), and [03-sla-analytics-graphql-surface.md](03-sla-analytics-graphql-surface.md) on current `main`: Flyway V11 + `JpaSlaAnalyticsStore` remain the durable path, GraphQL status/window/metrics + open/compute mutations stay tenant-scoped, zero denominators stay insufficient (never 100%), and `PublicUptimeClaimMode.DISABLED` continues to block public uptime/reliability claims. Partner/OCPI/payment/`CommercialActivationGate` remain **DISABLED**. No operator dashboard or Trust Layer public uptime claim.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `07751620` (post `#341`/`#343`/`#357` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| SLA schema | Flyway `V11__sla_reliability_analytics_foundation.sql` | observation windows + metric snapshots |
| Durable store | `JpaSlaAnalyticsStore` | `JpaSlaAnalyticsStoreIntegrationTests` |
| Service | `SlaAnalyticsService` — ratios/MTTR; public claim DISABLED | `SlaAnalyticsServiceTests` |
| GraphQL surface | `slaAnalyticsStatus` / window / metrics + open/compute mutations | `SlaAnalyticsGraphQlController` + schema |
| Operator policy mirror | `sla-analytics-policy` public claim DISABLED | `sla-analytics-policy.test.mjs` |
| Live / commercial gates | Stay DISABLED — no public uptime, partner, OCPI, payments | Explicit non-claim |

## Automated evidence

```bash
cd services/operations-service
./mvnw -Dtest=SlaAnalyticsServiceTests,JpaSlaAnalyticsStoreIntegrationTests,SlaAnalyticsGraphQlControllerTests,SlaAnalyticsMigrationTests test

cd ../../apps/operator-web
node --test tests/sla-analytics-policy.test.mjs

python3 tests/infrastructure/verify-ops04-sla-analytics-contract.py
```

## Coordination

- Avoids Worker A ADM-04 and Worker B FLT-03 (`#363`).
- Avoids open peers (`#353`–`#362`, `#308` OPS-01 UI).

## Not claimed

- Closure of [#53](https://github.com/Suthankan1/voltgrid/issues/53) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Operator dashboard UI / Trust Layer public uptime
- Firmware live push / remote hardware OTA (OPS-01 lane)
- Partner/OCPI/payment/`CommercialActivationGate` enablement
