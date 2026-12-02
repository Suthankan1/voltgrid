# ENR-01 verification dossiers

Product foundation residual for [#57](https://github.com/Suthankan1/voltgrid/issues/57) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64). Gates remain **DISABLED**. No live grid / V2G claims.

| Dossier | Focus |
| --- | --- |
| [01-load-management-foundation.md](01-load-management-foundation.md) | Flyway V43 + `LoadManagementService` foundation |
| [02-jpa-load-management-store.md](02-jpa-load-management-store.md) | Durable `JpaLoadManagementStore` |
| [03-load-management-graphql-surface.md](03-load-management-graphql-surface.md) | GraphQL static surface + dynamic fail-closed |
| [04-load-management-tip-regression.md](04-load-management-tip-regression.md) | Tip regression + Mac static contract |

Mac gate: `tests/infrastructure/verify-enr01-load-management-contract.py`.
