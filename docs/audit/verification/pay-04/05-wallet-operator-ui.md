# PAY-04 — Wallet operator UI

Dated 2026-12-02 (Asia/Colombo). Frontend residual over landed Station GraphQL
`walletStatus` / `walletAccountByOwner` on tip after #433.
Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

## Scope

1. Operator `/admin/wallet` chrome over wallet status (optional owner probe via
   `OPERATOR_WALLET_OWNER_SUBJECT_ID`).
2. Fail-closed: `WalletLiveMode` stays DISABLED; live top-up/capture/payout never enable.
3. Unavailable ≠ empty; no invented organization id.
4. Admin nav entry only; no live money-movement mutation chrome.

## Evidence

```bash
cd apps/operator-web
node --test tests/wallet-policy.test.mjs tests/wallet-model.test.mjs
# pass
```

## Not claimed

- Live top-up / capture / payout enablement
- Closure of #50 / #64
- Partner/OCPI/CommercialActivationGate enablement
