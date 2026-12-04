# 18. Multi-replica browser sessions

Status: Selected under AUD-NEW-012. Software runtime and isolated PostgreSQL/Keycloak verification are merged (see completion evidence for #988/#989/#1121). Production topology, secret distribution, sizing, redundancy, rollout approval and isolated restore remain open under B-SESSION (GitHub #520 is CLOSED; closure does not authorize production). Observation refreshed 2026-12-04 against main `7f26cedb`.

## Context

Driver Web and Operator Web use opaque session cookies and hold OIDC tokens in a server-side store. The optional directory store supports sequential access from independent processes. Both apps coordinate refresh in process memory. Directory writes and deletion are separate operations, so concurrent processes cannot guarantee that logout wins against a stale write. See [the Operator session decision](0002-operator-browser-session-architecture.md#current-implementation).

The development infrastructure already uses private PostgreSQL with verified TLS and distinct service database identities. Its single-AZ instance is sized for development. Production session availability requires a deployment decision about database redundancy, capacity, backup access and recovery targets.

## Selected topology

Run each BFF behind its own origin with interchangeable replicas. Store login transactions and sessions in PostgreSQL using distinct databases and separate least-privilege credentials for Driver and Operator. A shared PostgreSQL deployment can host both databases when roles, connections and failure budgets are isolated. Use a separate migration identity. Keep opaque cookies, backend bearer-token validation and tenant permissions in their existing trust boundaries.

Each BFF uses the primary for session reads and writes. Store the live session grant separately from the encrypted token envelope. Reads require an unexpired live grant. Use environment-scoped keys to encrypt token envelopes before storage and bind each envelope to its app and record identity. Store the encryption key ID with the ciphertext. Rotate by writing with the new key and accepting older keys through the maximum surviving session lifetime. Keep keys in the deployment secret store and require TLS hostname verification. Redact opaque handles, credentials and token material from logs and traces.

## Required concurrency behavior

- Consume an OIDC login transaction atomically and check its expiry. A consumed transaction stays unavailable to another callback.
- Serialize provider refresh and organization updates by locking the token envelope. Use short database lock waits and a bounded provider response time. Under the lock, re-read the current grant and envelope and refresh only when still eligible.
- Logout removes the live grant in a separate commit. Session reads then return anonymous even while a provider refresh is in flight. Logout waits for the locked envelope, consumes its latest token and revokes that token after committing. Concurrent logout requests can consume the envelope only once.
- A refresh may store the rotated token for a pending revocation while holding the token-envelope lock. It must check the live grant again before exposing tokens or persisting authorization state. Refresh and organization updates never recreate a grant. Re-authentication creates a fresh opaque handle.
- On an ambiguous provider response, remove the grant and require re-authentication. When the database connection fails after rotation, a failed retry with the previous token also requires re-authentication. A provider revocation error leaves the application grant invalid. Verification must record the scope of any retry mechanism separately.
- Authorize organization changes using the existing backend membership checks. Validate resource permissions in Station and Operations for each protected operation.
- Enforce expiry and capacity at the database boundary. Use indexed, bounded expiry cleanup and cap connection pools, lock waits and provider requests. Fail closed for missing production configuration, unavailable keys or an unreachable store.
- A database backup can contain historical sessions. Restore into an isolated namespace and invalidate the restored sessions before serving traffic. A recovery drill should demonstrate that prior logout remains effective.

## Alternatives and costs

The directory adapter is suitable for local development and simple restart tests. Shared file locks, atomic capacity and cross-host filesystem failure behavior would require a separate compatibility and recovery design.

Sticky routing reduces cross-replica requests during normal operation. A process restart or rebalancing still needs durable session state and coordination.

Redis can provide expiry and atomic updates. A refresh implementation would still need to coordinate token rotation with the identity provider and fence writes after lease loss. PostgreSQL uses the existing database tooling, private connectivity and recovery expertise. It adds database traffic to authentication and makes BFF availability depend on the primary. Size connection pools, measure lock wait and token refresh latency, and decide production capacity from those observations.

## Database contract

The [initial SQL migration](../../infrastructure/postgresql/browser-sessions/001-session-store.sql) applies to one empty BFF database under its migration role. Grant the runtime role schema usage and execute access to the named functions. Keep table access with the migration role. Each operation uses a 32-byte hash of a newly generated opaque handle. Ciphertext and its key identifier are stored together. Application-side sealing and key rotation are part of the runtime integration.

Issue a new session by calling `issue_session` in a short read-committed transaction. The database sets the expiry, caps the requested lifetime at eight hours, and bounds the store at 10,000 envelopes. A revoked envelope counts toward the cap until collected. Schedule `purge_expired_sessions` with bounded batches and measure issuance contention before rollout.

For refresh, keep `lock_session` and `rotate_envelope` in one read-committed transaction on the same pooled connection. Set bounded connection, statement, lock and provider timeouts. Use the locked row's revision for updates and re-read the grant before returning an authenticated result. Logout calls `revoke_grant` and commits before calling `take_revoked_envelope` in a separate short transaction. The take waits for any rotation and returns the latest envelope once. Release the connection before the provider revocation call.

## Verification before rollout

Use independent processes or containers for both BFFs against a common PostgreSQL fixture. Cover simultaneous refresh and token rotation, anonymous session reads while logout waits on a provider call, logout during session persistence, organization membership changes, expiry, revocation, restart, database outage, capacity, and key rotation. Inspect persisted rows and logs for token redaction and authenticated encryption. Exercise the production configuration path and confirm missing prerequisites prevent authenticated access. Record measured results and rollout configuration before enabling this topology.

Run `python3 integration-tests/browser-sessions/test-postgres-store.py -v` against an isolated PostgreSQL 18.6 container to verify the database boundary with independent clients. Use the runtime matrix below to verify the application integration. Production availability and deployment approval require separate evidence.

## Runtime configuration

Apply `001-session-store.sql` and `002-login-transactions.sql` separately in each application's database as its migration role. Configure a distinct runtime login for each BFF. Grant that login `CONNECT` only to its own database, `USAGE` on `voltgrid_bff` and `EXECUTE` on the contract functions. The permitted functions are `issue_session`, `read_session`, `lock_session`, `rotate_envelope`, `revoke_grant`, `take_revoked_envelope`, `purge_expired_sessions`, `issue_login` and `take_login`. The runtime login needs no table privileges or DDL grants. Review default database `PUBLIC` grants when provisioning the two databases.

Set the following server-only variables using the application prefix `VOLTGRID_OPERATOR_SESSION_` or `VOLTGRID_DRIVER_SESSION_`.

| Suffix | Value |
| --- | --- |
| `DATABASE_URL` | PostgreSQL URL with credentials, database name and TLS hostname. Use URI encoding for credentials. The runtime sets the connection security policy, so the URL takes no query parameters. |
| `DATABASE_CA` | PEM CA chain when the server certificate does not use a CA trusted by the Node.js runtime. |
| `KEYS` | JSON object keyed by encryption-key ID. Each value is a 32-byte key encoded as unpadded Base64url. |
| `ACTIVE_KEY` | ID of the key used for new or updated envelopes. Other configured keys can decrypt surviving envelopes. |

Distribute the new key to all replicas before changing the active key. Keep the old key through the maximum session lifetime of the final replica that wrote with it. Store keys and database credentials in the deployment secret store and rotate them independently.

The shared adapter uses AES-256-GCM with a random nonce. It authenticates the app name, record type, opaque handle hash and key identifier as associated data. The database remains authoritative for expiry and revision. Login transactions have five-minute and 1,000-record limits and are consumed once through an atomic delete. Session admission is capped at 10,000 envelopes per database and reclaims expired envelopes in bounded batches. The runtime releases its transaction after persisting a rotation and reads the current grant again before returning the access token. The first committed logout removes the grant. A separate collector waits for the in-flight envelope owner and revokes the latest provider refresh token.

Production startup validates the auth-store configuration for configured OIDC. Protected operations remain fail-closed when a database or required key is unavailable. A logout that cannot commit the grant removal returns HTTP 503 so the user can retry. A collection failure after the grant commits leaves the application session revoked. Local development and isolated loopback OIDC fixtures can still use the existing adapters when the PostgreSQL configuration is absent.

## Runtime fixture

From the repository root, install the two app dependency sets and Chromium, then run `node --test integration-tests/browser-sessions/test-postgres-runtime.mjs`. The fixture launches isolated PostgreSQL and Keycloak, uses the normal BFF auth route handlers in independent process pairs and validates real signed tokens at a controlled organization-access endpoint. The release workflow invokes the same fixture for full candidates.

The fixture verifies the database and runtime boundary. Production rollout still requires owner approval, database redundancy and failover planning, capacity measurement, secret distribution and an isolated restore drill that invalidates historical sessions before accepting live traffic.
