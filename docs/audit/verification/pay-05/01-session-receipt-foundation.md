# PAY-05 session receipt foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#27](https://github.com/Suthankan1/voltgrid/issues/27).

## Scope

1. Flyway `V31__session_receipt_foundation.sql` — `session_receipts` (append-only) + per-org sequences; one ISSUED final per session; SETTLED requires `payment_intent_id`.
2. `SessionReceiptIssuanceService` issues from frozen PAY-01 quote components; recalculates actual usage with `TariffBillCalculator`.
3. `CALCULATED` → `ISSUED` + `UNSETTLED`; missing/invalid meters → `PENDING` (no fabricated final total). Never labels UNSETTLED as a paid invoice.
4. Idempotent re-issue returns existing row; in-place mutation rejected and audited. Permissions `RECEIPT_READ` / `RECEIPT_ISSUE`.

Licensed payment capture and `CommercialActivationGate` stay unwired. Tax/legal field approval remains external.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=SessionReceiptIssuanceServiceTests,SessionReceiptMigrationTests test
# BUILD SUCCESS
```

## Not claimed

- Driver download / finance export UI
- Payment capture, refunds/credit notes, or SETTLED without gateway intent
- Counsel-verified invoice legal text
- Closure of #27
