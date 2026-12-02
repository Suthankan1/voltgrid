# PAY-06 Verification

Verification evidence for **PAY-06: Refunds/disputes/reconciliation** ([Issue #25](https://github.com/Suthankan1/voltgrid/issues/25)).

## Reports

- [01-refund-reconciliation-foundation.md](01-refund-reconciliation-foundation.md) — Append-only LKR ledger, local refunds with DISABLED provider payout, webhook inbox + discrepancy queue; no real funds.
- [02-refund-graphql-surface.md](02-refund-graphql-surface.md) — GraphQL refund status/list/request; `providerPayoutStatus` DISABLED; `fundsTransferred` false.
- [03-refunds-tip-regression.md](03-refunds-tip-regression.md) — Tip re-verification + Mac static no-live-payout gate (Refs #64).
- [04-operator-refunds-ui.md](04-operator-refunds-ui.md) — Operator `/refunds` chrome (fail-closed).
