# FLT-03 Verification

Verification evidence for **FLT-03: Reimbursement** ([Issue #43](https://github.com/Suthankan1/voltgrid/issues/43)).

## Reports

- [01-reimbursement-foundation.md](01-reimbursement-foundation.md) — Policies/claims foundation; `ReimbursementPayoutMode.DISABLED`; accounting export only.
- [02-jpa-reimbursement-store.md](02-jpa-reimbursement-store.md) — Durable JPA store on V41; payout gate remains DISABLED.
- [03-reimbursement-graphql-surface.md](03-reimbursement-graphql-surface.md) — GraphQL status/policy/claims; `payoutApplied` always false.
- [04-reimbursement-tip-regression.md](04-reimbursement-tip-regression.md) — Tip re-verification; payout remains DISABLED (no live payouts).
- [05-operator-reimbursement-ui.md](05-operator-reimbursement-ui.md) — Operator `/reimbursements` chrome; payout DISABLED; accounting export only.
