# ENR-02 — operator smart charging UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#58](https://github.com/Suthankan1/voltgrid/issues/58) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `smartChargingStatus` + `smartChargingSchedulesBySite` into operator-web `/smart-charging`. Live SetChargingProfile dispatch stays **DISABLED**; readiness stays **unguaranteed**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `2c9c2133` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getSmartChargingSnapshot` | API + model tests |
| Fail-closed policy | `interpretSmartChargingStatus` | Policy test |
| `/smart-charging` chrome | gate copy + schedules via `?siteId=` | Page + component test |
| Dispatch / readiness | always disabled / false | Policy + chrome |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/smart-charging-policy.test.mjs tests/smart-charging-model.test.mjs tests/smart-charging-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs

python3 tests/infrastructure/verify-enr-02-smart-charging-contract.py
```

## Not claimed

- Full #58 / #64 closure
- Live SetChargingProfile dispatch enablement
- Readiness guarantees
- Plan/override mutation chrome in this slice
