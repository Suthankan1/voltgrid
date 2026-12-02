# ENR-04 — operator V2G / demand-response UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#63](https://github.com/Suthankan1/voltgrid/issues/63) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `v2gStatus` + `v2gProgramEnrollmentsBySite` into operator-web `/v2g`. Grid export and bidirectional dispatch stay **DISABLED**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `3cfb6ac8` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getV2gSnapshot` | API + model tests |
| Fail-closed policy | `interpretV2gStatus` | Policy test |
| `/v2g` chrome | gate copy + enrollments via `?siteId=` | Page + component test |
| Export / dispatch | always disabled / false | Policy + chrome |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/v2g-policy.test.mjs tests/v2g-model.test.mjs tests/v2g-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs

python3 tests/infrastructure/verify-enr-04-v2g-contract.py
```

## Not claimed

- Full #63 / #64 closure
- Live grid export enablement
- Bidirectional session dispatch
- Enroll mutation chrome in this slice
