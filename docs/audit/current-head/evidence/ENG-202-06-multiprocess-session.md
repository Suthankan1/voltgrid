# ENG-202-06 — Multi-process session behavior

| Field | Value |
| --- | --- |
| Task | `ENG-202-06` / #583 |
| Parent | #4 |
| Candidate base | `035c97f9782a2d6c2587c909418eef60d83f76a5` (+ this PR tip) |
| Credit | ADR 0018 shared Postgres store; X-FE-004 / browser-sessions runtime |

## Acceptance mapping

| Criterion | Implementation | Evidence |
| --- | --- | --- |
| Independent processes — lock coordination | Two `psql` clients: refresh holds `lock_session`, logout waits, then `take_revoked_envelope` observes rotated ciphertext without resurrecting the grant | `test_logout_cannot_be_undone_by_an_in_flight_refresh` |
| Capacity | Store rejects `issue_session` at 10 000 active envelopes | `test_capacity_and_duration_bounds` |
| Revocation visibility | Stale/revision-checked snapshots rejected; directory login `take` admits exactly one of two spawned Node processes | `test_runtime_has_no_direct_table_access_and_rejects_stale_snapshots`; operator + driver `login-store` “one of two processes receives the directory record” |
| Cross-process BFF peers (hosted) | Independent Next workers share Postgres; peers rotate once; logout wins; revoked sessions survive restart | `integration-tests/browser-sessions/test-postgres-runtime.mjs` (release-candidate `browser-sessions` job) |

## Commands (local this tip)

```sh
python3 integration-tests/browser-sessions/test-postgres-store.py -v
# → 5 pass / 0 fail

# From apps/operator-web and apps/driver-web
pnpm exec node --test tests/login-store.test.mjs
# → 3 pass / 0 fail each (includes two-process directory take)
```

## Changes in this delivery

- Evidence document only (no production code changes). Existing multi-process fixtures re-executed on current main.

## Limitations

- Full Keycloak + dual Next.js `test-postgres-runtime.mjs` not re-run locally (Docker builds + IdP); covered by release-candidate `browser-sessions` on candidate merges.
- Tracker ledger deferred (exclusive writer).
