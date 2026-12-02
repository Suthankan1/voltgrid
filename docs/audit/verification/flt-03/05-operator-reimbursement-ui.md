# FLT-03 — operator reimbursement UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#43](https://github.com/Suthankan1/voltgrid/issues/43) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `reimbursementStatus` + `fleetReimbursementClaims` into operator-web `/reimbursements`. Bank/payroll payout stays **DISABLED**; accounting export remains allowed.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `eb93c1a2` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getReimbursementSnapshot` | API + model tests |
| Fail-closed policy | `interpretReimbursementStatus` | Policy test |
| `/reimbursements` chrome | gate copy + claims via `?fleetId=` | Page + component test |
| Payout | always disabled | Policy + chrome |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/reimbursement-policy.test.mjs tests/reimbursement-model.test.mjs tests/reimbursement-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs

python3 tests/infrastructure/verify-flt-03-reimbursement-contract.py
```

## Not claimed

- Full #43 closure
- Bank/payroll payout enablement
- Publish/submit/review/approve/reject/export mutation chrome in this slice
- Live commercial activation / settlement enablement
