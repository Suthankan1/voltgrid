# PAY-05 session receipt GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#27](https://github.com/Suthankan1/voltgrid/issues/27) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Query `sessionReceipt(organizationId, receiptId)` — `RECEIPT_READ`.
2. Mutation `issueSessionReceipt(input)` — issues from frozen PAY-01 quote via `SessionReceiptIssuanceService`.
3. `paymentCaptureEnabled` always `false`; `paidInvoiceClaim` true only for SETTLED with paymentIntentId.
4. UNSETTLED / PENDING never advertised as paid invoices; licensed gateway stays DISABLED.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=SessionReceiptIssuanceServiceTests,SessionReceiptGraphQlControllerTests test
# BUILD SUCCESS
```

## Not claimed

- Driver download / finance export UI
- SETTLED without licensed gateway intent
- Closure of #27 / #64

Tip regression: [03-session-receipt-tip-regression.md](03-session-receipt-tip-regression.md).
