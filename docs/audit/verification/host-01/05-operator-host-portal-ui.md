# HOST-01 — operator host portal UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#38](https://github.com/Suthankan1/voltgrid/issues/38) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `hostPortalStatus` + `hostOwnedSites` into operator-web `/host-sites`. Finance views stay **DISABLED**; uptime percentages are never invented.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `e19ba997` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getHostPortalSnapshot` | API + model tests |
| Fail-closed policy | `interpretHostPortalStatus` | Policy test |
| `/host-sites` chrome | gate copy + assigned sites | Page + component test |
| Finance / uptime | always disabled / false | Policy + chrome |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/host-portal-policy.test.mjs tests/host-portal-model.test.mjs tests/host-portal-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs

python3 tests/infrastructure/verify-host-01-host-portal-ui-contract.py
```

## Not claimed

- Full #38 / #64 closure
- Finance / revenue / settlement chrome
- Invented uptime percentages
- Host finance view enablement
