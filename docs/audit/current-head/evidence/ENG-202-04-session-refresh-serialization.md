# ENG-202-04 — Session refresh serialization

| Field | Value |
| --- | --- |
| Task | `ENG-202-04` / #581 |
| Parent | #4 |
| Candidate base | `035c97f9782a2d6c2587c909418eef60d83f76a5` (+ this PR tip) |

## Acceptance mapping

| Criterion | Implementation | Evidence |
| --- | --- | --- |
| Concurrent refresh of one session | In-process `refreshLocks` serialize `refresh()`; shared Postgres path uses `updateSession` revision check so only one peer rotates | Operator `R.3D concurrent refresh: rotate` (single token request, both waiters observe rotated access token); `test_rotation_is_revision_checked_and_preserves_expiry` |
| Refresh-token rotation | Successful grant stores provider `refresh_token` (or retains current) before membership verify | `R.3D concurrent refresh: rotate` asserts `fixture-refresh-rotated` |
| Replay rejection | Provider `invalid_grant` on reused prior refresh clears the local session; Postgres rejects stale snapshots | New `R.3D refresh rotation rejects replay of the prior refresh token`; `test_runtime_has_no_direct_table_access_and_rejects_stale_snapshots`; runtime fixture `refreshTokenMaxReuse = 0` |

Related race coverage (adjacent ENG-202-05): `R.3D concurrent refresh: logout/expire/reject` and `test_logout_cannot_be_undone_by_an_in_flight_refresh`.

## Commands

```sh
# From apps/operator-web
pnpm exec node --test tests/oidc-provider.test.mjs
# → 66 pass / 0 fail / 0 skip

# From repository root
python3 integration-tests/browser-sessions/test-postgres-store.py -v
# → 5 pass / 0 fail
```

## Changes in this delivery

- `apps/operator-web/tests/oidc-provider.test.mjs` — explicit prior-refresh replay rejection after rotation
- Evidence document only otherwise (no production auth changes)

## Limitations

- Full multi-process Keycloak refresh race remains in `integration-tests/browser-sessions/test-postgres-runtime.mjs` (Docker + builds); not re-run in this slice beyond the SQL store suite.
- Tracker ledger deferred (exclusive writer).

## Hosted CI note (transient)

Post-#1188 tip CI saw Authorization Flow E2E `Port 8082 was already in use` and Operations image scan Maven Central **429**. Classified transient; re-triggered without product changes.
