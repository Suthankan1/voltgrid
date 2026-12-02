# PAY-04 wallet GraphQL surface

Dated 2026-12-01 (Asia/Colombo). GraphQL product surface for [#50](https://github.com/Suthankan1/voltgrid/issues/50).

## Scope

1. Queries: `walletStatus`, `walletAccount`, `walletAccountByOwner`.
2. Mutations: `openSandboxWallet`, `creditSandboxWallet`, `holdSandboxWallet`.
3. `WalletLiveMode.DISABLED` — `liveMoneyMovementAuthorized` always false; no live top-up/capture/payout.
4. Tenant ORG_READ / ORG_MANAGE; balances as decimal strings.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=WalletGraphQlControllerTests test
```

## Not claimed

- Live acquirer top-up / capture / payout
- Closure of #50

Tip regression: [04-wallet-tip-regression.md](04-wallet-tip-regression.md).
