# PAY-07 — operator promotions UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#51](https://github.com/Suthankan1/voltgrid/issues/51) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `promotionStatus` + `promotionRules` into operator-web `/promotions`. Live session application stays **DISABLED**; historic bills stay immutable.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `2c9c2133` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getPromotionSnapshot` | API + model tests |
| Fail-closed policy | `interpretPromotionStatus` | Policy test |
| `/promotions` chrome | gate copy + sandbox rules | Page + component test |
| Live apply | always disabled | Policy + chrome |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/promotion-policy.test.mjs tests/promotion-model.test.mjs tests/promotion-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs

python3 tests/infrastructure/verify-pay07-promotions-contract.py
```

## Not claimed

- Full #51 / #64 closure
- Live session discount application
- Historic bill mutation
- Publish-sandbox mutation chrome in this slice
