# FLT-01 verification dossiers

Product foundation residual for [#41](https://github.com/Suthankan1/voltgrid/issues/41) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64). Gates remain **DISABLED**.

| Dossier | Focus |
| --- | --- |
| [01-fleet-depot-foundation.md](01-fleet-depot-foundation.md) | Flyway V37 + `FleetPortalService` foundation |
| [02-jpa-fleet-store.md](02-jpa-fleet-store.md) | Durable `JpaFleetStore` (in-memory demoted) |
| [03-fleet-portal-graphql-surface.md](03-fleet-portal-graphql-surface.md) | GraphQL queries/mutations + finance fail-closed |
| [04-fleet-portal-tip-regression.md](04-fleet-portal-tip-regression.md) | Tip regression + Mac static contract |
| [05-operator-fleet-portal-ui.md](05-operator-fleet-portal-ui.md) | Operator Web `/fleets` registry; finance/readiness stay DISABLED |

Mac gate: `tests/infrastructure/verify-flt01-fleet-portal-contract.py`.
