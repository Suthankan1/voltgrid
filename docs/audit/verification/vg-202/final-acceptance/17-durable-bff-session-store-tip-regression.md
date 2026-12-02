# VG-202 — Durable BFF session store tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#4](https://github.com/Suthankan1/voltgrid/issues/4) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #4).

Tip-refreshes landed [14-durable-shared-bff-session-store.md](14-durable-shared-bff-session-store.md). Recreates closed empty `#322` content on tip `d3c11be8` (new PR; do not reopen `#322`).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `d3c11be8bb934d2fa8637d1d7f035dd0f9a504ff` (`#360`+`#367`+`#369`–`#371` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Peer logout invalidation | Directory store `delete` visible to peer process `get` | `auth-store-shared.test.mjs` |
| Expired reclaim | Stale JSON unlinked on peer `get` | Cross-process reclaim test |
| Capacity rejection | `create` throws when full after reclaim | Capacity exhaust test |
| Opaque handle | Tokens stay server-side; browser holds handle only | Existing shared-store cases |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/auth-store-shared.test.mjs
```

## Coordination

- Avoids open peer lanes (OPS-07 / AUTH-02 / DRV-09) and open tip PRs.
- Preferred VG-202 durable BFF residual; Ops dual-context revoke left to Worker A.

## Not claimed

- Managed Redis/Postgres session service or encrypted-at-rest KMS wrapping
- Cross-region active-active session routing
- Closure of #4 / #64
- Commercial activation enablement
