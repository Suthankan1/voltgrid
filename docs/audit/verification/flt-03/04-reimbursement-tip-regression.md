# FLT-03 — reimbursement tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#43](https://github.com/Suthankan1/voltgrid/issues/43) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #43).

Original cells [01-…](01-reimbursement-foundation.md), [02-…](02-jpa-reimbursement-store.md), [03-…](03-reimbursement-graphql-surface.md). Re-verifies reimbursement policies/claims, accounting export, and **gates DISABLED** (`ReimbursementPayoutMode.DISABLED`; `payoutApplied=false`). Accounting export only; no live bank/payroll payouts.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f9bd59be5ce7e8dc4f86c1ff125ac493` (`#341`+`#343`+`#357` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema policies/claims | Flyway `V41__reimbursement_claim_foundation.sql` | Migration tests |
| Payout DISABLED | `ReimbursementService.PAYOUT_MODE` | Unit + GraphQL |
| Accounting export only | `exportReimbursementClaim` / `accountingExportAllowed` | GraphQL tests |
| payoutApplied always false | `FleetReimbursementClaimView` | GraphQL asserts |
| Operator policy mirror | `reimbursement-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-flt-03-reimbursement-contract.py

cd services/station-service
./mvnw -Dtest=ReimbursementServiceTests,ReimbursementMigrationTests,ReimbursementGraphQlControllerTests,JpaReimbursementStoreIntegrationTests test

cd apps/operator-web
node --test tests/reimbursement-policy.test.mjs
```

## Coordination

- Avoids `#353`–`#359` and other open PRs (`#308`, `#319`–`#322`, `#324`, `#327`, `#334`, `#337`–`#352`, `#360`–`#361`).

## Explicit non-claims

- Automatic bank/payroll payout
- Finance UI shell
- Closure of #43 / #64
- CommercialActivationGate / live settlement
