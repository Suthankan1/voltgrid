# 18. Multi-replica browser sessions

Status: Selected for implementation under AUD-NEW-012. Application and deployment verification remain open.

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

Run `python3 integration-tests/browser-sessions/test-postgres-store.py -v` against an isolated PostgreSQL 18.6 container to verify the database boundary with independent clients. The Driver and Operator applications still use their existing adapters. The app integration, production availability and key management need separate evidence.
