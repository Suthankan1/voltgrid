# FLT-02 verification dossiers

Product foundation residual for [#42](https://github.com/Suthankan1/voltgrid/issues/42) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64). Gates remain **DISABLED**.

| Dossier | Focus |
| --- | --- |
| [01-corporate-allowance-foundation.md](01-corporate-allowance-foundation.md) | Flyway V38 + `CorporateAllowanceService` foundation |
| [02-jpa-allowance-store.md](02-jpa-allowance-store.md) | Durable `JpaAllowanceStore` |
| [03-corporate-allowance-graphql-surface.md](03-corporate-allowance-graphql-surface.md) | GraphQL queries/mutations + settlement fail-closed |
| [04-corporate-allowance-tip-regression.md](04-corporate-allowance-tip-regression.md) | Tip regression + Mac static contract |
| [05-operator-corporate-allowance-ui.md](05-operator-corporate-allowance-ui.md) | Operator `/allowances` chrome; settlement stays DISABLED |

Mac gate: `tests/infrastructure/verify-flt02-corporate-allowance-contract.py`.
