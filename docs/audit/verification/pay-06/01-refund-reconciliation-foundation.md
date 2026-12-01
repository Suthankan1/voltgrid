# PAY-06 refund / reconciliation foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#25](https://github.com/Suthankan1/voltgrid/issues/25).

## Scope

1. Flyway `V32__refund_reconciliation_foundation.sql` — append-only `financial_ledger_entries`, `refund_requests`, `reconciliation_discrepancies`, idempotent `provider_webhook_inbox`.
2. `FinancialLedgerService` records balanced DEBIT/CREDIT pairs; refuses zero/negative amounts; idempotent keys.
3. `RefundRequestService` issues local refunds against ISSUED receipts; over-refund rejected; `provider_payout_status=DISABLED` (no real funds).
4. `ProviderWebhookInboxService` persists before acting; invalid signature → REJECTED; duplicate/currency mismatch → discrepancy queue; licensed gateway unwired.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=FinancialLedgerServiceTests,RefundRequestServiceTests,ProviderWebhookInboxServiceTests,RefundReconciliationMigrationTests test
# BUILD SUCCESS
```

## Not claimed

- Licensed provider capture/payout or signed production webhooks
- Finance UI / chargeback workflows end-to-end
- Closure of #25
