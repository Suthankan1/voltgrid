# INT-04 verification dossiers

Product foundation residual for [#61](https://github.com/Suthankan1/voltgrid/issues/61) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64). Gates remain **DISABLED**. No production Plug & Charge activation.

| Dossier | Focus |
| --- | --- |
| [01-plug-and-charge-readiness.md](01-plug-and-charge-readiness.md) | Flyway V4 + readiness foundation |
| [02-jpa-plug-and-charge-store.md](02-jpa-plug-and-charge-store.md) | Durable `JpaPlugAndChargeStore` |
| [03-plug-and-charge-graphql-surface.md](03-plug-and-charge-graphql-surface.md) | GraphQL surface + activation fail-closed |
| [04-plug-and-charge-tip-regression.md](04-plug-and-charge-tip-regression.md) | Tip regression + Mac static contract |

Mac gate: `tests/infrastructure/verify-int04-plug-and-charge-contract.py`.
