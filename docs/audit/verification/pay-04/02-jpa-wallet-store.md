# PAY-04 — JPA wallet store

- **Refs**: [#50](https://github.com/Suthankan1/voltgrid/issues/50), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #50)
- **Closes residual from**: [01-wallet-foundation.md](01-wallet-foundation.md) — Flyway V53 existed while runtime used `InMemoryWalletStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaWalletStore` on `wallet_accounts` |
| In-memory demotion | `InMemoryWalletStore` unit-test only |
| Live gate | Remains `WalletLiveMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaWalletStoreIntegrationTests,WalletServiceTests,WalletMigrationTests test
```

## Not claimed

- Live top-up/capture/payout; closure of #64
