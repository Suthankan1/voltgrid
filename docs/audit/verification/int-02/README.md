# INT-02 verification dossiers

Product foundation residual for [#46](https://github.com/Suthankan1/voltgrid/issues/46) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64). Gates remain **DISABLED**. Sandbox CDR reconcile only — no live partner settlement.

| Dossier | Focus |
| --- | --- |
| [01-roaming-settlement-foundation.md](01-roaming-settlement-foundation.md) | Flyway V55 + `RoamingSettlementService` foundation |
| [02-jpa-roaming-store.md](02-jpa-roaming-store.md) | Durable `JpaRoamingStore` |
| [03-roaming-settlement-graphql-surface.md](03-roaming-settlement-graphql-surface.md) | GraphQL sandbox surface + settlement fail-closed |
| [04-roaming-settlement-tip-regression.md](04-roaming-settlement-tip-regression.md) | Tip regression + Mac static contract |

Mac gate: `tests/infrastructure/verify-int02-roaming-settlement-contract.py`.
