# PAY-04 — wallet tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#50](https://github.com/Suthankan1/voltgrid/issues/50) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #50).

Original cells [01-…](01-wallet-foundation.md), [02-…](02-jpa-wallet-store.md), [03-…](03-wallet-graphql-surface.md). Re-verifies sandbox ledger open/credit/hold and **gates DISABLED** (`WalletLiveMode.DISABLED`; `liveMoneyMovementAuthorized`/`liveMoneyMovementAllowed` always false). No live top-up/capture/payout.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f9bd59be5ce7e8dc4f86c1ff125ac493` (`#341`+`#343`+`#357` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema sandbox wallets | Flyway `V53__wallet_foundation.sql` | Migration tests |
| Live mode DISABLED | `WalletService.LIVE_MODE` | Unit + GraphQL |
| No live money movement | Status/account views hard-code false | GraphQL asserts |
| Sandbox ledger only | open/credit/hold mutations | GraphQL + service |
| Operator policy mirror | `wallet-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-pay-04-wallet-contract.py

cd services/station-service
./mvnw -Dtest=WalletServiceTests,WalletMigrationTests,WalletGraphQlControllerTests,JpaWalletStoreIntegrationTests test

cd apps/operator-web
node --test tests/wallet-policy.test.mjs
```

## Coordination

- Avoids open PRs including AUTH-02 (Worker C) / HOST-02 (Worker A `#370`) and `#308`, `#319`–`#322`, `#324`, `#327`, `#334`, `#337`–`#340`, `#342`, `#346`–`#347`, `#349`–`#356`, `#358`–`#369`.

## Explicit non-claims

- Live acquirer top-up / capture / payout
- Closure of #50 / #64
- Partner/OCPI/CommercialActivationGate enablement
