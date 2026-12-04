# X-DOC-002 ADR reconciliation

Evidence for [X-DOC-002 #558](https://github.com/Suthankan1/voltgrid/issues/558). Audited tree: `origin/main` `7f26cedb366e6e120d271f64e0e83811a495aaab` (Batch 004 closeout). Observation: 2026-12-04 (Asia/Colombo).

## Status vocabulary

| Status | Meaning |
| --- | --- |
| `accepted` | Design decision recorded and not superseded |
| `implemented` | Decision reflected in current source/config within stated scope |
| `verified` | Focused tests or hosted evidence support the implemented scope |
| `selected` | Chosen topology/design; software and/or deployment verification incomplete |
| `historical` | Decision remains valid as design; runtime environment retired or scoped to past milestone |
| `blocked_external` | Software path may exist; production/owner/provider evidence still required |
| `superseded` | Replaced by a later ADR (link required) |

Design approval ≠ production rollout. Issue closure ≠ external acceptance evidence.

## ADR set completeness

Tracked ADR markdown files under `docs/adr/` (excluding README): **18** (`0001`–`0018`). Index in `docs/adr/README.md` lists the same 18 paths. No additional ADR files present at the audited SHA. No supersession links between ADRs were found (0018 extends 0002 rather than superseding it).

## Reconciliation table

| ADR | Documented status in file | Current disposition | Primary source / evidence | Gaps / gates |
| --- | --- | --- | --- | --- |
| 0001 Human OIDC | (no Status section; Selected Approach) | `accepted` + `implemented` + `verified` (local/CI fixtures) | OIDC fixtures under `integration-tests/oidc/`; BFF OIDC config fail-closed paths; Driver/Operator auth tests | Production IdP topology remains owner-gated |
| 0002 Operator browser sessions | Selected Approach + Current implementation | `accepted` + `implemented`; multi-replica store detailed in 0018 | `apps/operator-web` session BFF; opaque cookies; server-side tokens | Production shared topology → B-SESSION / historically #520 |
| 0003 Org & ownership | Selected Approach | `accepted` + `implemented` (software) | Station/Operations tenant predicates; membership checks | Cross-tenant proof is per-operation; not every API claimed here |
| 0004 Roles & permissions | Selected Approach | `accepted` + `implemented` (software) | Operations GraphQL authz (#539 evidence); Driver fail-closed (#540) | Org-picker complexity and broader FE gaps remain separate tasks |
| 0005 Device authentication | Selected Approach | `accepted` + `implemented` (software) | Station OCPP credential binding / connection generation fencing | Physical charger activation remains external |
| 0006 Internal service identities | Selected Approach | `accepted` + `implemented` | Service identity keys in Compose/env; gRPC metadata auth | Production secret distribution owner-gated |
| 0007 Token fingerprint keys | Selected Approach | `accepted` + `implemented` | Authorization Service token fingerprinting / HMAC key env | Key rotation/production KMS lifecycle owner-gated |
| 0008 Administrative audit trail | Selected Approach | `accepted` + `implemented` (partial product surface) | Operator diagnostics/audit paths as present | Completeness of every admin mutation not claimed |
| 0009 Secure configuration profiles | Selected Approach | `accepted` + `implemented` | Spring profiles; fail-closed production session config | — |
| 0010 Migration compatibility | Selected Approach | `accepted` + `implemented` | Flyway under each service; forward-only migrations | — |
| 0011 TLS & network boundaries | (no Status; decision body) | `accepted` + `implemented` (software); local TLS fixture env-limited | Loopback binds; TLS guidance; Station TLS tests | **B-OPENSSL-TLS**: cloud OpenSSL 3.0.13 lacks `x509 -not_before/-not_after` |
| 0012 Distributed reliability | Accepted | `accepted` + `implemented` + `verified` (suite evidence) | Outbox + Kafka consumers; Batch 003/004 backend aggregates | — |
| 0013 Bounded data access | Accepted | `accepted` + `implemented` | GraphQL pagination bounds; DB lifecycle docs | Unbounded endpoints remain a continuing audit theme elsewhere |
| 0014 DevSecOps / supply chain | Approved | `accepted` + `implemented` + `verified` (static) | SHA-pinned Actions; Dependabot weekly; security-scan/CodeQL; X-CI-009 | **B-FORK / #555**: hosted fork-secret isolation still lacks authorized fixture; GitHub #535 CLOSED without that proof |
| 0015 Observability / SRE | Approved | `accepted` + `implemented` (instrumentation); collectors optional locally | OTel spans/metrics; `observability/local` | Root Compose does not start Collector/Prometheus/Jaeger by default |
| 0016 OCPP meters & commands | Approved (amended) | `accepted` + `implemented` + `verified` (software) | Station MeterValues + command lifecycle; ADR 0016 invariants | Physical current flow / commercial activation external |
| 0017 Same-aggregate outbox ordering | Accepted | `accepted` + `implemented` + `verified` | Station outbox claim/SKIP LOCKED ordering tests | — |
| 0018 Multi-replica browser sessions | Selected for implementation under AUD-NEW-012; app/deployment verification open | `selected` → software `implemented` + `verified` in isolation; production `blocked_external` | `apps/shared-auth/*`; `infrastructure/postgresql/browser-sessions/`; #988/#989/#1121 evidence | **B-SESSION**: GitHub #520 CLOSED; production topology/sizing/TLS/secrets/restore still unconfirmed |

## Cross-cutting gate reconciliation (ADR-relevant)

| Gate | GitHub issue state (2026-12-04) | ADR relevance | Acceptance claim |
| --- | --- | --- | --- |
| B-SESSION | #520 CLOSED | 0002, 0018 | Software slices verified; production rollout **not** authorized by issue closure |
| B-GOV | #527 CLOSED | 0014 | Ruleset active with zero required approving reviews; independent review still required by policy |
| B-FORK | #535 CLOSED; #555 OPEN | 0014 | Static least-privilege verified; hosted fork proof still missing → keep #555 open |
| B-OPENSSL-TLS | (environment) | 0011 | Local Station TLS expiry fixture incompatible with cloud OpenSSL 3.0.13 |

## Supersession

No ADR is marked superseded. ADR 0018 **extends** ADR 0002's session model with a PostgreSQL multi-replica topology; it does not replace 0002's opaque-cookie / BFF ownership decisions.

## Method

1. Enumerated `docs/adr/0*.md` vs README index (set equality).
2. Read each ADR status/decision section.
3. Cross-checked representative source paths and existing completion evidence at audited main.
4. Distinguished design / software verification / external production acceptance.

## Limits

- This task does not re-run full backend or browser suites; it credits prior evidence with SHA/PR references already in the completion tracker.
- Per-operation authorization completeness is not re-proven for every GraphQL field.
- Parent roadmap issue #64 is CLOSED on GitHub while the assignment still treats it as the parent tracking issue; this ADR reconciliation does not reopen it.
