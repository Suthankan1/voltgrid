# 05 — Engineering microtask backlog: VG-201 through VG-209

## How to use this backlog

Each row is one bounded work item. The task is **audit first, implement only if still missing**. A task that is already correctly implemented and tested should be marked `ALREADY_VERIFIED` with evidence, not reimplemented.

The original milestone issues and their full acceptance criteria remain authoritative:

- #3 VG-201
- #4 VG-202
- #5 VG-203
- #6 VG-204
- #7 VG-205
- #8 VG-206
- #9 VG-207
- #10 VG-208
- #11 VG-209

| Task ID | Parent | Microtask | Required work and acceptance evidence |
|---|---:|---|---|
| ENG-201-01 | #3 | Reconcile VG-201 historical findings | Map each BUG-001–BUG-011 finding to current source, regression test, commit and current status. |
| ENG-201-02 | #3 | Verify OCPP sequence-number bounds | Test minimum, normal, maximum accepted and rejected sequence numbers at the current request boundary. |
| ENG-201-03 | #3 | Verify transaction-completeness loop termination | Prove bounded execution for maximum accepted input and rejection of pathological sequence gaps. |
| ENG-201-04 | #3 | Verify stale-station outbox publication | Prove an automatic stale/offline transition writes the same authoritative event path as an explicit disconnect. |
| ENG-201-05 | #3 | Verify WebSocket reconnect ownership | Reproduce old-session-close-after-new-session-open; only the current generation may mark the station offline. |
| ENG-201-06 | #3 | Verify connector timestamp monotonicity | Test older, equal and newer status timestamps and deterministic tie-breaking. |
| ENG-201-07 | #3 | Verify registration transaction boundary | Prove station registration cannot partially persist related state when a later write fails. |
| ENG-201-08 | #3 | Re-run VG-201 regression suite | Run focused and full Station tests on current main; attach exact command and SHA. |
| ENG-202-01 | #4 | Reconcile human identity entry points | Inventory BFF routes, OIDC callbacks, backend HTTP/GraphQL and gRPC identities; identify trust boundaries. |
| ENG-202-02 | #4 | Verify issuer/audience/JWKS validation | Add or verify negative tests for wrong issuer, audience, signature, expiry, not-before and key rotation. |
| ENG-202-03 | #4 | Verify BFF login/callback/redirect safety | Test state, nonce, PKCE where applicable, CSRF/origin checks, open redirects and callback replay. |
| ENG-202-04 | #4 | Verify session refresh serialization | Test concurrent refresh of one session, refresh-token rotation and replay rejection. |
| ENG-202-05 | #4 | Verify logout/expiry race behavior | Race refresh, session save, logout and expiry; prove logout cannot be undone by a late save. |
| ENG-202-06 | #4 | Verify multi-process session behavior | Use independent processes or containers to test lock coordination, capacity and revocation visibility. |
| ENG-202-07 | #4 | Verify current organization role on every sensitive action | Test role downgrade and membership revocation without waiting for a stale JWT to expire. |
| ENG-202-08 | #4 | Complete role-permission-resource matrix | Map OWNER/ADMIN/OPERATOR/SUPPORT/FINANCE/TECHNICIAN/DRIVER/HOST/FLEET permissions to every API operation. |
| ENG-202-09 | #4 | Verify tenant propagation | Trace tenant identity from authenticated principal through resolver, service, repository, event and export. |
| ENG-202-10 | #4 | Verify device credential lifecycle | Test enrollment, station binding, hashing/fingerprinting, expiry, rotation, revocation and reconnect. |
| ENG-202-11 | #4 | Verify fingerprint key lifecycle | Test active/previous key versions, rotation, migration and fail-closed startup when production secrets are missing. |
| ENG-202-12 | #4 | Verify denied-action audit coverage | Prove denied actions are recorded with server-derived actor, tenant, action, target and correlation, without secrets. |
| ENG-202-13 | #4 | Verify restricted runtime database identities | Start each service using its intended runtime DB login; prove least privilege and forbidden DDL/audit mutation. |
| ENG-202-14 | #4 | Reconcile VG-202 external evidence | List provider MFA/recovery, human accessibility and production IdP evidence still requiring an owner/provider. |
| ENG-203-01 | #5 | Inventory every transport | Record effective TLS/auth settings for HTTP, WSS, gRPC, Kafka, PostgreSQL, ALB and internal service calls. |
| ENG-203-02 | #5 | Verify HTTP/TLS trust chain | Test trusted CA/hostname success and wrong CA, wrong hostname, expiry and plaintext rejection. |
| ENG-203-03 | #5 | Verify OCPP WSS identity | Test authenticated station handshake, certificate/credential binding, rotation and revoked-device rejection. |
| ENG-203-04 | #5 | Verify gRPC TLS identity | Test trusted service identity, wrong CA, expired certificate, plaintext and unauthorized client. |
| ENG-203-05 | #5 | Verify Kafka TLS/authentication | Test broker identity, client auth, certificate rotation, unauthorized topic access and outage recovery. |
| ENG-203-06 | #5 | Verify PostgreSQL hostname verification | Prove production-like datasource configuration validates CA and hostname, not merely encrypted transport. |
| ENG-203-07 | #5 | Review trusted proxy boundaries | Test forwarded headers, host/proto spoofing, WebSocket upgrade and redirect handling. |
| ENG-203-08 | #5 | Verify network reachability policy | Enumerate exposed ports and prove internal-only services are unreachable from unauthorized networks. |
| ENG-203-09 | #5 | Verify secret/certificate rotation | Rotate each supported identity/transport secret without insecure fallback; document rollback/re-enrollment. |
| ENG-203-10 | #5 | Validate Terraform transport posture | Run fmt, validate, plan-only and IaC scans; no apply. |
| ENG-203-11 | #5 | Verify isolated local profile | Prove development Compose endpoints are loopback-bound and test credentials cannot leak into production profiles. |
| ENG-204-01 | #6 | Reconstruct outbox transaction contract | Trace domain write, outbox insert, relay claim, publish and acknowledgement; document at-least-once semantics. |
| ENG-204-02 | #6 | Verify aggregate ordering | Prove same-aggregate events preserve causal order across concurrent relay instances. |
| ENG-204-03 | #6 | Verify relay lease/fencing | Test stale worker resumes after lease expiry and cannot publish/acknowledge over a newer owner. |
| ENG-204-04 | #6 | Verify bounded retry policy | Test retry count, backoff, terminal failure and queue progress after a poison event. |
| ENG-204-05 | #6 | Verify dead-letter/quarantine path | Test DLT unavailable, tenant-scoped receipt, operator review and safe replay. |
| ENG-204-06 | #6 | Verify consumer idempotency | Deliver duplicates concurrently and prove one authoritative projection transition. |
| ENG-204-07 | #6 | Verify stale/equal-timestamp event ordering | Test event sequence/version tie-breaks and stale event rejection. |
| ENG-204-08 | #6 | Verify station connection fencing | Run two Station Service contexts and prove stale socket/worker cannot override current connection ownership. |
| ENG-204-09 | #6 | Verify peer-session dispatch behavior | Reconcile merged PR #422 and prove dispatch defers when another instance owns the OCPP session. |
| ENG-204-10 | #6 | Fault-inject database and broker outages | Prove recovery without lost committed events, duplicate side effects or unbounded retry loops. |
| ENG-204-11 | #6 | Verify replay safety | Prove replay checks tenant ownership, event identity, authorization, idempotency and projection version. |
| ENG-205-01 | #7 | Inventory all GraphQL collection fields | List every collection field, default page size, maximum, sort order, tenant scope and backing repository method. |
| ENG-205-02 | #7 | Verify server-enforced pagination | Test omitted, zero, negative, over-limit and very large page arguments at every layer. |
| ENG-205-03 | #7 | Verify stable cursor semantics | Test duplicate sort keys, concurrent inserts, cursor tampering and deterministic next/previous pages. |
| ENG-205-04 | #7 | Verify query cardinality/workload limits | Test depth, complexity, aliases, nested collections and result cardinality; reject expensive query shapes. |
| ENG-205-05 | #7 | Verify tenant-aware indexes | Inspect migrations and EXPLAIN plans for representative tenant-scoped high-volume queries. |
| ENG-205-06 | #7 | Verify optimistic locking | Test concurrent updates and conflict responses for stations, connectors, tickets and other versioned aggregates. |
| ENG-205-07 | #7 | Verify sequence-gap bounds | Test bounded gap calculation, overflow behavior and explicit incomplete/unknown semantics. |
| ENG-205-08 | #7 | Verify retention dry-run | Test classification, legal hold, tenant scope, audit, dry-run report and no-delete default. |
| ENG-205-09 | #7 | Verify restore and replay | Restore a PostgreSQL backup in an isolated environment and replay the documented event set; reconcile counts/checksums. |
| ENG-205-10 | #7 | Verify DB runtime roles | Prove application runtime cannot own schema, alter migrations or rewrite immutable audit records. |
| ENG-205-11 | #7 | Verify migration compatibility | Upgrade from the supported previous schema and validate all Flyway checksums; never rewrite applied migrations. |
| ENG-205-12 | #7 | Verify representative query/load limits | Run bounded synthetic load and record p95/p99, query plans, pool saturation and memory. |
| ENG-206-01 | #8 | Inventory workflow permissions | Review every workflow trigger, token permission, secret exposure, fork behavior and reusable workflow boundary. |
| ENG-206-02 | #8 | Verify fork PR isolation | Prove untrusted fork code cannot access deployment secrets or privileged write tokens. |
| ENG-206-03 | #8 | Verify dependency scanning | Run SCA for Maven and pnpm lockfiles; classify findings and document upgrade/exception evidence. |
| ENG-206-04 | #8 | Verify secret scanning | Run Gitleaks/history scan where permitted; rotate exposed secrets rather than merely deleting text. |
| ENG-206-05 | #8 | Verify SBOM generation | Generate machine-readable SBOM for every releasable backend/frontend artifact and retain it with SHA. |
| ENG-206-06 | #8 | Verify image and IaC scanning | Scan Docker images, Terraform and deployment artifacts; disposition Critical/High findings. |
| ENG-206-07 | #8 | Verify build provenance | Define immutable build provenance, artifact digest, signer identity and release verification. |
| ENG-206-08 | #8 | Verify action pinning and upgrades | Pin actions to reviewed SHAs; create a controlled update policy and Node runtime compatibility plan. |
| ENG-206-09 | #8 | Verify vulnerability exception process | Require owner, reason, compensating control, expiry and re-review date for every exception. |
| ENG-207-01 | #9 | Inventory current telemetry | Map logs, metrics, traces and correlation propagation across HTTP, GraphQL, gRPC, OCPP, outbox and Kafka. |
| ENG-207-02 | #9 | Verify trace propagation | Test trace context across Station → Authorization and Station outbox → Kafka → Operations. |
| ENG-207-03 | #9 | Verify redaction | Test logs/traces for tokens, credentials, card data, personal data and sensitive payload fields. |
| ENG-207-04 | #9 | Define SLI/SLO semantics | Define denominators, windows, exclusions and freshness for successful start, availability, stale rate and MTTR. |
| ENG-207-05 | #9 | Verify metric correctness | Test missing data, zero denominator, duplicates, reordering, clock skew and tenant isolation. |
| ENG-207-06 | #9 | Verify alerts | Test alert fire/clear, deduplication, routing, silence policy and actionable runbook links. |
| ENG-207-07 | #9 | Assign operational ownership | Identify owner, escalation path, coverage hours and paging policy; owner must approve the rota. |
| ENG-207-08 | #9 | Complete recovery runbooks | Document outage detection, mitigation, restore, replay, rollback, verification and escalation. |
| ENG-207-09 | #9 | Run local recovery drills | Exercise DB restore, Kafka outage, poison event, certificate expiry and service restart; record measured outcomes. |
| ENG-208-01 | #10 | Inventory OCPP 2.0.1 coverage | Map supported message types, payload schemas, state transitions and unimplemented profile features. |
| ENG-208-02 | #10 | Verify station identity at handshake | Prove known station ID without valid credentials cannot connect as that station. |
| ENG-208-03 | #10 | Verify transaction lifecycle invariants | Test Started/Updated/Ended, duplicate, missing, late and out-of-order events. |
| ENG-208-04 | #10 | Verify meter normalization | Test units, multipliers, cumulative registers, delivered-energy deltas and invalid readings. |
| ENG-208-05 | #10 | Verify command lifecycle | Test request, correlation, accepted/rejected, timeout, late response, disconnect and observed physical/session result. |
| ENG-208-06 | #10 | Verify command authorization | Test tenant, station ownership, role, capability, expiry, idempotency and audit before dispatch. |
| ENG-208-07 | #10 | Verify malformed/oversized protocol frames | Test invalid JSON, invalid CALL/CALLRESULT/CALLERROR, oversized payload and unsupported message types. |
| ENG-208-08 | #10 | Verify simulator multi-instance scenarios | Test two service contexts, connection fencing, reconnect and peer dispatch without claiming physical-hardware acceptance. |
| ENG-208-09 | #10 | Verify hardware evidence boundaries | Record actual supported OEM/EVSE model, firmware, security profile and physical test results; no simulated evidence substitution. |
| ENG-209-01 | #11 | Define release-candidate SHA | Freeze one exact commit, dependency lock state and immutable artifact digests. |
| ENG-209-02 | #11 | Re-run complete software evidence pack | Run all required backend, frontend, database, integration, security and infrastructure checks on the same SHA. |
| ENG-209-03 | #11 | Reconcile all Critical/High findings | Verify fixes or obtain authorized written risk acceptance; no silent deferral. |
| ENG-209-04 | #11 | Prepare independent penetration test | Define scope, accounts, environment and evidence handling; obtain independent report. |
| ENG-209-05 | #11 | Prepare representative load/recovery test | Define 5,000-station workload assumptions, metrics, fault scenarios and recovery criteria; do not claim success before execution. |
| ENG-209-06 | #11 | Complete G1–G8 human acceptance | Run approved usability/accessibility/security/human checks and record actual participants/results with consent. |
| ENG-209-07 | #11 | Complete external release gates | Verify counsel, provider, partner, hardware, IdP, production network and owner evidence. |
| ENG-209-08 | #11 | Produce signed release evidence | Attach commit SHA, CI, SBOM, provenance, migration, rollback, backup and owner attestation. |

## Completion rule

The milestone is not complete when the tasks have been coded. Every applicable acceptance criterion must have evidence at the same release candidate SHA. External evidence remains separately blocked until supplied by the responsible human or partner.
