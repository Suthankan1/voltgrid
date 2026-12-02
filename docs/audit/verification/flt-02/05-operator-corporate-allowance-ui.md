# FLT-02 — operator corporate allowance UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#42](https://github.com/Suthankan1/voltgrid/issues/42) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `corporateAllowanceStatus` + `fleetAllowanceRules` into operator-web `/allowances`. Provider settlement stays **DISABLED**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `837cc637` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getCorporateAllowanceSnapshot` | API + model tests |
| Fail-closed policy | `interpretCorporateAllowanceStatus` | Policy test |
| `/allowances` chrome | gate copy + rules via `?fleetId=` | Page + component test |
| Settlement | always disabled | Policy + chrome |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/corporate-allowance-policy.test.mjs tests/corporate-allowance-model.test.mjs tests/corporate-allowance-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs

python3 tests/infrastructure/verify-flt02-corporate-allowance-contract.py
```

## Not claimed

- Full #42 closure
- Provider settlement / corporate billing agreement enablement
- Create/reserve/consume/release mutation chrome in this slice
- Live authorization/tariff/start wiring
