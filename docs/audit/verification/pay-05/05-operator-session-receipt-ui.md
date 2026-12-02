# PAY-05 — operator session receipt UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#27](https://github.com/Suthankan1/voltgrid/issues/27) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires Station GraphQL `sessionReceipt` into operator session-detail overview via `?receiptId=`. **UNSETTLED/PENDING** remain estimate records; `paymentCaptureEnabled` stays false; paid-invoice claims stay false in this shell.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `a7458172` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Policy gates | `interpretSessionReceiptGate` | Policy test |
| Presentation | `buildSessionReceiptModel` + SessionReceiptPanel | Model/policy tests |
| Session overview wire | `?receiptId=` on session detail | Page snippets |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/session-receipt-policy.test.mjs
pnpm exec tsc --noEmit

python3 tests/infrastructure/verify-pay-05-receipts-contract.py
```

## Not claimed

- Full #27 / #64 closure
- Live licensed payment capture
- Tax counsel / SETTLED paid-invoice commercial delivery
- Finance export
