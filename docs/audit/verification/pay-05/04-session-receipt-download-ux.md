# PAY-05 — session receipt download UX

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#27](https://github.com/Suthankan1/voltgrid/issues/27) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Adds authenticated `sessionReceipt` fetch + downloadable JSON/text presentation in driver-web History. **UNSETTLED/PENDING** are labeled estimate records — not a paid invoice. `paymentCaptureEnabled` stays false; licensed gateway / finance export remain DISABLED. No invented tax/legal copy.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `3ce153fa` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getSessionReceipt` → Station GraphQL | Node API test |
| JSON/text artifacts | `formatSessionReceiptDownload*` | Node download test |
| History UX | `/history` + `SessionReceiptDownloadControls` | Chrome model + page wire |
| Refuse paid-invoice claims | capture DISABLED shell | Unit tests |
| History export still off | `DriverHistoryExportMode.DISABLED` | Existing history policy |

## Automated evidence

```bash
cd apps/driver-web
node --test tests/session-receipt-download.test.mjs tests/session-receipt-api.test.mjs tests/driver-chrome-model.test.mjs

python3 tests/infrastructure/verify-pay-05-receipts-contract.py
```

## Not claimed

- Full #27 closure / tax counsel sign-off
- Finance export / SETTLED paid-invoice commercial delivery
- Live licensed payment capture
