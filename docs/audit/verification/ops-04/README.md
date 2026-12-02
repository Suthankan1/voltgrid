# OPS-04 verification dossiers

Product foundation residual for [#53](https://github.com/Suthankan1/voltgrid/issues/53) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64). Gates remain **DISABLED**. No public uptime claims.

| Dossier | Focus |
| --- | --- |
| [01-sla-analytics-foundation.md](01-sla-analytics-foundation.md) | Flyway V11 + `SlaAnalyticsService` foundation |
| [02-jpa-sla-analytics-store.md](02-jpa-sla-analytics-store.md) | Durable `JpaSlaAnalyticsStore` |
| [03-sla-analytics-graphql-surface.md](03-sla-analytics-graphql-surface.md) | GraphQL surface + public-claim fail-closed |
| [04-sla-analytics-tip-regression.md](04-sla-analytics-tip-regression.md) | Tip regression + Mac static contract |
| [05-operator-sla-analytics-ui.md](05-operator-sla-analytics-ui.md) | Operator Web `/sla` dashboard; public uptime claims stay DISABLED |

Mac gate: `tests/infrastructure/verify-ops04-sla-analytics-contract.py`.
