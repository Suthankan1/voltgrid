# X-FE-004 authenticated browser session lifecycle

Task [#524](https://github.com/Suthankan1/voltgrid/issues/524) extends the shared-session PostgreSQL and Keycloak runtime fixture to exercise both production Next.js applications with real Chromium pages. It builds on the [membership lifecycle](https://github.com/Suthankan1/voltgrid/pull/510) and [shared-store runtime acceptance](https://github.com/Suthankan1/voltgrid/pull/1121). The deployment baseline was main at `773ef1d3357d66b75428ec230c9a197724371f64` after [PR #1124](https://github.com/Suthankan1/voltgrid/pull/1124).

## Operator return path

The authenticated Operator layout redirects an anonymous protected navigation with a same-origin return path. [`proxy.ts`](../../../../apps/operator-web/src/proxy.ts) derives the path from the actual request. The login form forwards it to the BFF, which stores the allowlisted destination in the single-use OIDC login transaction. The callback checks it again before redirecting. API routes, authentication routes, unrecognized destinations, URL fragments, and query parameters are excluded. A missing destination or an older login transaction returns to the Operator home page. Driver Web retains its existing navigation allowlist and sign-in link.

## Evidence by journey

| Journey | Browser and backend assertion |
| --- | --- |
| Sign-in and safe return | Operator redirects the protected station route to login and returns to it after a real Keycloak authorization code flow. Driver presents its private-route sign-in gate and returns to the vehicle route after authentication. Both browsers render a private record fetched with a signed user bearer and matching tenant. |
| Responsive and multiple tabs | Each app uses a desktop tab and a 360-pixel mobile tab sharing a browser session. The mobile view displays the authenticated record without horizontal overflow. |
| Expired access token during active use | The fixture waits for a stored access token to expire and reloads the authenticated page. It verifies the protected read and a rotated refresh token in the persisted session. |
| Membership downgrade | Operator changes from Owner to Support and the audit record disappears while the session stays authenticated. Driver moves to Site Host and the vehicle list is withheld. The signed fixture returns permission failures for the downgraded request. |
| Membership revocation, reload and stale action | The mobile page loses private content after navigation. An Operator organization-switch request gets HTTP 401. A Driver command submitted from the previously rendered desktop page gives a denial. The fixture counts GraphQL requests and verifies that neither stale action nor the revoked page reaches GraphQL. |
| Replica restart | The running Next.js process stops and restarts against the same PostgreSQL state. Restoring the revoked browser cookie and fixture membership does not restore an authenticated session. |
| Normal logout and absolute session expiry | Sign-out is submitted through each app's normal browser control. A second tab observes the invalidated session. A separate authenticated session is expired in PostgreSQL and a new page load receives no private content or GraphQL access. |
| Refresh racing logout | The existing two-process suite holds a real Keycloak refresh rotation while a peer revokes the shared grant. It checks immediate access denial, latest-token revocation and no resurrection across process restart. |
| Actual Station and Operations permissions | The existing cross-service membership lifecycle uses real Station and Operations deployments and verifies a signed request, a role downgrade and a denied request after membership revocation. The new browser fixture verifies signed claims independently and controls its synthetic tenant membership and GraphQL records. |

## Running the checks

Build both apps with `pnpm --dir apps/operator-web build` and `pnpm --dir apps/driver-web build`. Then run `VOLTGRID_BROWSER_PAGES=1 node --test integration-tests/browser-sessions/test-postgres-runtime.mjs`. The release candidate's browser-session job runs this command. The fixture provisions isolated Docker containers and uses loopback listeners for the applications and signed membership backend. It generates ephemeral credentials and removes the containers and processes it started.

The browser coverage verifies navigations, reloads, session probes and attempted actions. An idle tab observes changed permissions on its next server interaction.

The two authenticated production browser cases passed locally with zero failures or skips. The existing Operator Chromium security, membership, organization-picker and navigation selection passed 15 cases. Operator Web passed 471 unit tests, TypeScript, and its production build. Driver Web regression coverage applies to the unchanged Driver product source.
