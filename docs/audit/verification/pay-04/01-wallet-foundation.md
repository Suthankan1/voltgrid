# PAY-04 wallet/credits foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#50](https://github.com/Suthankan1/voltgrid/issues/50).

## Scope

1. Flyway `V53__wallet_foundation.sql` — sandbox wallets; live_money_movement_authorized=false.
2. `WalletService` — open/credit/hold sandbox balances; no live capture/payout.
3. `WalletLiveMode.DISABLED`.
4. Operator-web `wallet-policy` mirrors the gate.

Real payments / partner / OCPI / `CommercialActivationGate` stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=WalletServiceTests,WalletMigrationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/wallet-policy.test.mjs
# pass
```

## Not claimed

- Live acquirer top-up
- Closure of #50
