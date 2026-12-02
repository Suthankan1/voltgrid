# DRV-07 — driver route planner chrome wire

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#55](https://github.com/Suthankan1/voltgrid/issues/55) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `routePlannerStatus` / `routePlan` into driver-web `/route`. Licensed routing provider stays **DISABLED**. Arrival SoC and charger-availability stay **unguaranteed** (false) even if payloads echo true.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `739d22e2` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getDriverRoutePlanner` | API + chrome tests |
| Fail-closed policy | `interpretRoutePlannerStatus` / `interpretRoutePlan` | Policy test |
| `/route` chrome | gate copy + optional plan via `?planId=` | Page wire |
| Guarantees | always false | Policy + chrome |

## Automated evidence

```bash
cd apps/driver-web
node --test tests/route-planner-policy.test.mjs tests/route-planner-chrome.test.mjs tests/driver-shell-foundation.test.mjs

python3 tests/infrastructure/verify-drv-07-route-planner-contract.py
```

## Not claimed

- Full #55 closure
- Licensed map/routing provider enablement
- Guaranteed arrival SoC or charger availability
- Live planRoute mutation chrome in this slice
