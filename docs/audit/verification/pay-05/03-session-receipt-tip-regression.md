# PAY-05 — session receipt tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#27](https://github.com/Suthankan1/voltgrid/issues/27) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #27).

Original cells [01-…](01-session-receipt-foundation.md) and [02-…](02-session-receipt-graphql-surface.md). Re-verifies immutable LKR session receipts from PAY-01 quote snapshots and **no live payments** (`paymentCaptureEnabled=false`; UNSETTLED ≠ paid invoice; licensed gateway unwired).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f9bd59be5ce7e8dc4f86c1ff125ac493` (`#341`+`#343`+`#357` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Append-only receipts | Flyway `V31__session_receipt_foundation.sql` | Migration tests |
| Issue from frozen quote | `SessionReceiptIssuanceService` | Unit tests |
| UNSETTLED on issue | `ReceiptPaymentStatus.UNSETTLED` | Unit + GraphQL |
| paymentCaptureEnabled false | `SessionReceiptView.from` hard-codes `false` | Static + GraphQL |
| paidInvoiceClaim only SETTLED | `isPaidInvoiceClaim()` | Domain + GraphQL |

## Automated evidence

```bash
python3 tests/infrastructure/verify-pay-05-receipts-contract.py

cd services/station-service
./mvnw -Dtest=SessionReceiptIssuanceServiceTests,SessionReceiptMigrationTests,SessionReceiptGraphQlControllerTests test
```

## Coordination

- Avoids `#353` (DRV-04), `#355` (INT-03), and other open PRs (`#308`, `#319`–`#322`, `#324`, `#327`, `#334`–`#335`, `#337`–`#352`, `#354`).

## Explicit non-claims

- Driver download / finance export UI
- Payment capture, refunds, or SETTLED without gateway intent
- Counsel-verified invoice legal text
- Closure of #27 / #64
