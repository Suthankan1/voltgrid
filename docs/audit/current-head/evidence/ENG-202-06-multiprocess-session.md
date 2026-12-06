# ENG-202-06 — Multi-process session behavior

| Field | Value |
| --- | --- |
| Task | `ENG-202-06` / #583 |
| Parent | #4 |
| Tested SHA | this PR tip (docs + verification on base `035c97f9782a2d6c2587c909418eef60d83f76a5`) |
| Credit | ADR 0018 shared Postgres store; X-FE-004 / browser-sessions runtime |

## Acceptance mapping

| Criterion | Implementation | Evidence |
| --- | --- | --- |
| Independent processes — lock coordination | Two `psql` clients race `lock_session` vs `revoke_grant` / `take_revoked_envelope`; dual Next route workers share Postgres | `test_logout_cannot_be_undone_by_an_in_flight_refresh`; runtime `signed-in peers rotate once, logout wins…` (operator + driver) |
| Capacity | Store rejects issue at 10 000 envelopes; runtime fills capacity then denies callback | `test_capacity_and_duration_bounds`; runtime expire/tampered suite capacity assertion |
| Revocation visibility | Peer observes logout/revocation; revoked handle stays dead across worker restart; directory login `take` admits one of two Node processes | Runtime peer tests; operator + driver `login-store` two-process take |
| Database outage fail-closed | Both apps deny when Postgres unreachable | Runtime `both applications fail closed during an actual database outage` |

## Commands (executed this tip)

```sh
python3 integration-tests/browser-sessions/test-postgres-store.py -v
# → 5 pass / 0 fail

# From apps/operator-web and apps/driver-web
pnpm exec node --test tests/login-store.test.mjs
# → 3 pass / 0 fail each

# Dual-worker Keycloak + Postgres fixture (no VOLTGRID_BROWSER_PAGES)
node --test integration-tests/browser-sessions/test-postgres-runtime.mjs
# → 6 pass / 0 fail / 0 skip (duration ~78s)
# Cases: operator+driver peer rotate/logout/restart; expire/tamper/capacity;
#        operator logout-vs-org-update race; dual-app DB outage
```

Artifact: `/opt/cursor/artifacts/eng-202-06-postgres-runtime.log`

## Changes in this delivery

- Evidence document only (no production code changes).

## Limitations

- Chromium page lifecycle (`VOLTGRID_BROWSER_PAGES=1`) not re-run in this slice; peer/worker coverage above does not require production Next builds.
- Docs-only PR scope skips release-candidate `browser-sessions` job; local runtime execution is the identified acceptance evidence for this tip.
- Tracker ledger deferred (exclusive writer).
