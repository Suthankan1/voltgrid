# PAY-05 Verification

Verification evidence for **PAY-05: Receipts/invoices** ([Issue #27](https://github.com/Suthankan1/voltgrid/issues/27)).

## Reports

- [01-session-receipt-foundation.md](01-session-receipt-foundation.md) — Immutable LKR session receipts from tariff quote snapshots; UNSETTLED is not a paid invoice; licensed gateway unwired.
- [02-session-receipt-graphql-surface.md](02-session-receipt-graphql-surface.md) — GraphQL `sessionReceipt` / `issueSessionReceipt`; paymentCaptureEnabled false; UNSETTLED ≠ paid invoice.
- [03-session-receipt-tip-regression.md](03-session-receipt-tip-regression.md) — Tip re-verification; payment capture remains DISABLED (no live payments).
- [04-session-receipt-download-ux.md](04-session-receipt-download-ux.md) — Driver-web sessionReceipt fetch + downloadable JSON/text; UNSETTLED ≠ paid invoice.
- [05-operator-session-receipt-ui.md](05-operator-session-receipt-ui.md) — Operator session-detail receipt chrome; capture DISABLED.
