# AUTH-02 verification dossiers

Offline idToken / local-list residual deferred from AUTH-01 ([#22](https://github.com/Suthankan1/voltgrid/issues/22)) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64). Gates remain **DISABLED**. No live `SendLocalList`.

| Dossier | Focus |
| --- | --- |
| [01-offline-id-token-local-list-foundation.md](01-offline-id-token-local-list-foundation.md) | `OfflineLocalListMode.DISABLED` policy foundation |
| [02-offline-id-token-graphql-surface.md](02-offline-id-token-graphql-surface.md) | GraphQL + operator policy mirror |
| [03-offline-id-token-tip-regression.md](03-offline-id-token-tip-regression.md) | Tip regression + Mac static contract |
| [04-offline-id-token-operator-ui.md](04-offline-id-token-operator-ui.md) | Operator `/admin/offline-local-list` chrome (fail-closed) |

Mac gate: `tests/infrastructure/verify-auth02-offline-id-token-contract.py`.
