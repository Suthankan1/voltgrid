# FLT-03 reimbursement GraphQL surface

Dated 2026-12-01 (Asia/Colombo). GraphQL product surface for [#43](https://github.com/Suthankan1/voltgrid/issues/43).

## Scope

1. Queries: `reimbursementStatus`, `fleetReimbursementPolicy`, `fleetReimbursementClaims`, `fleetReimbursementClaim`.
2. Mutations: publish policy, submit/review/approve/reject claim, `exportReimbursementClaim` (accounting only).
3. `ReimbursementPayoutMode.DISABLED` — `payoutApplied` always false; no bank/payroll path.
4. Tenant ORG_READ / ORG_MANAGE; org-scoped claim/policy reads.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=ReimbursementGraphQlControllerTests test
```

## Not claimed

- Bank/payroll payout
- Closure of #43
- CommercialActivationGate / live settlement

Tip regression: [04-reimbursement-tip-regression.md](04-reimbursement-tip-regression.md).
