# PAY-06 — Operator refunds UI

Dated 2026-12-02 (Asia/Colombo). Frontend residual over landed Station GraphQL
`refundProviderStatus` / optional `refundRequests` on tip after #439.
Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

## Scope

1. Operator `/refunds` chrome over `refundProviderStatus`.
2. Optional receipt probe via `OPERATOR_REFUND_RECEIPT_ID` → `refundRequests`.
3. Fail-closed: provider payout stays DISABLED; `fundsTransferred` never enables.
4. Unavailable ≠ empty; no invented organization/receipt ids.
5. Workspace nav entry only; no provider payout mutation chrome.

## Evidence

```bash
cd apps/operator-web
node --test tests/refund-policy.test.mjs tests/refund-model.test.mjs
# pass
```

## Not claimed

- Licensed provider payout / chargeback workflows
- Closure of #25 / #64
- Partner/OCPI/payment enablement
