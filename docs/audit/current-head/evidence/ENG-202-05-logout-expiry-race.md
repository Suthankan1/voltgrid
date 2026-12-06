# ENG-202-05 — Logout / expiry race behavior

| Field | Value |
| --- | --- |
| Task | `ENG-202-05` / #582 |
| Parent | #4 |
| Candidate base | `035c97f9782a2d6c2587c909418eef60d83f76a5` (+ this PR tip) |
| Credit | PR #512 session fencing; VG-202R.3D refresh races |

## Acceptance mapping

| Criterion | Implementation | Evidence |
| --- | --- | --- |
| Race refresh vs logout | In-process `refreshLocks` + logout `waitForRefresh`; refresh aborts save when handle deleted | `R.3D concurrent refresh: logout`; new `R.3D late refresh completion cannot resurrect a logged-out session` |
| Race refresh vs absolute expiry | Expiry during in-flight refresh leaves session unauthenticated | `R.3D concurrent refresh: expire` |
| Late save cannot undo logout | Memory path skips `sessions.save` when handle/token mismatch; Postgres `revoke_grant` + revision-checked `rotate_envelope` leaves no readable session | New late-refresh resurrection test (revokes rotated grant); `test_logout_cannot_be_undone_by_an_in_flight_refresh` |
| Independent sessions | Logout of one handle leaves peers intact | `R.3D callback replaces the old handle and logout leaves an independent session intact` |

## Commands

```sh
# From apps/operator-web
pnpm exec node --test tests/oidc-provider.test.mjs
# → 66 pass / 0 fail / 0 skip

# From repository root
python3 integration-tests/browser-sessions/test-postgres-store.py -v
# → 5 pass / 0 fail (includes logout-vs-refresh lock race)
```

## Changes in this delivery

- `apps/operator-web/tests/oidc-provider.test.mjs` — explicit late-refresh-after-logout non-resurrection + rotated-token revoke
- Evidence document

## Limitations

- Full multi-process Keycloak runtime (`test-postgres-runtime.mjs`) not re-run in this slice.
- Tracker ledger deferred (exclusive writer).

## Hosted CI note (transient)

Post-#1188 tip CI failed Verify cross-service membership revocation during image build with Maven Central **429**. Classified transient; re-triggered without product changes.
