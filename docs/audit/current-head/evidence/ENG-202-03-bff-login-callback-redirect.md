# ENG-202-03 — BFF login/callback/redirect safety

| Field | Value |
| --- | --- |
| Task | `ENG-202-03` / #580 |
| Parent | #4 |
| Candidate tree | `f805322a84321234ead45a2cd8569362029c08f6` (+ this PR tip) |
| Credit | PR #512 (one-time login consume); VG-202R.3C operator OIDC matrix |

## Acceptance mapping

| Criterion | Implementation | Evidence |
| --- | --- | --- |
| State | Login stores random `state`; callback uses `expectedState` via openid-client | Operator `OIDC-05/06/20`; login issues unique state |
| Nonce | Login stores random `nonce`; callback uses `expectedNonce` | Operator `OIDC-13` |
| PKCE S256 | Login issues verifier + challenge; callback supplies `pkceCodeVerifier` | Operator `PROVIDER-01` / `OIDC-12` |
| CSRF / origin | Logout (and operator switch-org / admin mutations) require `Origin === appOrigin()` | Operator `R.3E`; new operator cookie/CSRF assertions; new driver `auth-origin-csrf.test.mjs` |
| Open redirects | Callback redirects only through `operatorReturnPath` / `driverReturnPath` allow-lists; callback URL built from configured `appOrigin()` | Operator `sanitizeInternalReturnPath`; driver chrome return-path negatives including `//`, absolute URLs, traversal |
| Callback replay | `consumeBrowserLogin` removes the record before exchange; concurrent callbacks admit one success | Operator `OIDC-07/10/23/24`; shared `login-store-contract` one-shot take |

Driver login/callback routes mirror the operator pattern (`apps/driver-web/src/app/api/auth/{login,callback}/route.ts`): fixed redirect URI on `appOrigin()`, PKCE/state/nonce, consume-once, ambiguous query rejection.

## Commands (local)

```sh
# Operator — from apps/operator-web
pnpm exec node --test \
  tests/oidc-provider.test.mjs \
  tests/login-store.test.mjs \
  tests/routes.test.mjs \
  tests/browser-cookie-contract.test.mjs
# → 74 pass / 0 fail / 0 skip

# Driver — from apps/driver-web
pnpm exec node --test \
  tests/login-store.test.mjs \
  tests/driver-auth-chrome.test.mjs \
  tests/oidc-startup.test.mjs \
  tests/aud-new-002-auth-fail-closed.test.mjs \
  tests/auth-origin-csrf.test.mjs
# → 29 pass / 0 fail / 0 skip
```

## Changes in this delivery

- `apps/operator-web/tests/browser-cookie-contract.test.mjs` — assert `sameOrigin` and cross-origin logout `403`
- `apps/driver-web/tests/auth-origin-csrf.test.mjs` — same-origin logout CSRF coverage
- `apps/driver-web/tests/driver-auth-chrome.test.mjs` — expand open-redirect negatives for return paths

## Limitations

- Full Driver BFF OIDC token-exchange matrix remains operator-led (`oidc-provider.test.mjs`); driver shares the same route contract and one-shot login store.
- Live Keycloak browser acceptance is covered by Operator Web CI / historical VG-202R.3C; not re-run locally in this slice.
- Tracker ledger (`TASKS.csv`) not updated here (exclusive-writer policy while other Batch 007 PRs are open).
