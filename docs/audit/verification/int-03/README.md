# INT-03 verification dossiers

Product foundation residual for [#44](https://github.com/Suthankan1/voltgrid/issues/44) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64). Gates remain **DISABLED**. Fixtures / sandbox only — no partner claims.

| Dossier | Focus |
| --- | --- |
| [01-partner-api-readiness.md](01-partner-api-readiness.md) | Flyway V50 + `PartnerApiReadinessService` foundation |
| [02-jpa-partner-api-store.md](02-jpa-partner-api-store.md) | Durable `JpaPartnerApiStore` |
| [03-partner-api-graphql-surface.md](03-partner-api-graphql-surface.md) | GraphQL sandbox surface + activation fail-closed |
| [04-partner-api-tip-regression.md](04-partner-api-tip-regression.md) | Tip regression + Mac static contract |

Mac gate: `tests/infrastructure/verify-int03-partner-api-contract.py`.
