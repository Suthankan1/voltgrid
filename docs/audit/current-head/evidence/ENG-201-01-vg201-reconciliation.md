# ENG-201-01 — VG-201 historical finding reconciliation

**Task:** ENG-201-01 / [#570](https://github.com/Suthankan1/voltgrid/issues/570)
**Observation UTC:** 2026-12-06T05:55:00Z
**Audited main:** `92ae26d3e81b3fb4468ea0365a5b9d1817d961e6`
**Historical VG-201 baseline:** `docs/audit/verification/vg-201/` (commit `71307b68…`)

## Acceptance

| Criterion | Result |
| --- | --- |
| Map BUG-001–BUG-011 (+ SEC-006, DATA-001/003 in #3 scope) | **PASS** — full matrix including BUG-004/005/006 |
| Re-verify historical limitations against current source | **PASS** — SEC-006 / DATA-001 rechecked on audited main |
| Distinguish milestone ownership | **PASS** — follow-ups named without inventing findings |

## Disposition matrix (current main `92ae26d3…`)

| Finding | Current disposition | Current evidence / source | Milestone ownership |
| --- | --- | --- | --- |
| BUG-001 completeness overflow | **Verified resolved** | `TransactionCompletenessService` `MAX_ENUMERATED_MISSING=10000` → `UNBOUNDED_SEQUENCE_GAP`; ingress `seqNo<=1_000_000`; unit tests | VG-201 / ENG-201-03 |
| BUG-002 stale outbox | **Verified resolved (engineering)** | Stale scan locks/rechecks + outbox writer; generation-aware offline path; evidence `vg-204/05-dual-context-connection-fencing.md` | ENG-201-04 re-verify / VG-204 #6 Refs |
| BUG-003 reconnect ownership | **Verified resolved (engineering)** | DB-backed `connectionGeneration` + `markOfflineIfGenerationMatches`; dual-context fencing tests | ENG-201-05 re-verify / VG-204 #6 Refs |
| BUG-004 outbox poison pill | **Verified resolved (engineering)** | `retry_count` + claim SQL excludes `retry_count >= 5`; `OutboxQuarantineReplayService` authorized replay; evidence `vg-204/10-outbox-retry-quarantine-replay.md` | VG-204 #6 (Refs; keep parent open) |
| BUG-005 unbounded GraphQL | **Verified resolved (engineering)** | Station + Operations `GraphQlSecurityConfiguration` depth/complexity/alias instrumentation; evidence `vg-205/08-station-graphql-workload.md` | VG-205 #7 (Refs; keep parent open) |
| BUG-006 outbox claim inversion | **Verified resolved (engineering)** | ADR 0017 + `docs/audit/verification/vg-204/08-same-aggregate-outbox-claim-ordering.md` | VG-204 #6 (Refs) |
| BUG-007 port collision | **Verified resolved** | Prometheus `127.0.0.1:9091`, auth gRPC `127.0.0.1:9090` | VG-201 |
| BUG-008 connector monotonicity | **Partially resolved / revisit** | Older timestamps rejected; equal-timestamp / tie contract under ENG-201-06 | ENG-201-06 / VG-205 |
| BUG-009 heartbeat offline→online | **Verified resolved** | Heartbeat/activity transitions + outbox path | VG-201 / ENG-201-04 related |
| BUG-010 equal timestamp projection | **Verified resolved (engineering)** | Sequenced apply + unsequenced equal-ts reject (`sequenceNumber`); evidence `vg-204/20-fencing-causal-tip-regression.md` | VG-204 #6 Refs |
| BUG-011 registration atomicity | **Partially resolved / revisit** | `@Transactional` present; forced mid-write rollback proof under ENG-201-07 | ENG-201-07 |
| SEC-006 compose bind addresses | **Verified resolved** on audited main | `observability/local/compose.yaml` and root `compose.yaml` publish only `127.0.0.1:*` (no `0.0.0.0` host binds) | Was VG-203; closed for local compose |
| DATA-001 id width | **Verified resolved** on audited main | Operations `V4__add_tenant_and_station_id_width.sql` widens `station_status_projections.station_id` to `VARCHAR(255)` (plus later V7) | Was VG-205 gap; schema parity present |
| DATA-003 meter index | **Verified resolved** | Station Flyway V13 composite index | VG-201 / VG-205 retention separate |

## Re-verification notes (Codex P1)

- Historical VG-201 text claimed observability still on `0.0.0.0` and operations projection still `VARCHAR(128)`. Those limitations are **stale** relative to audited main `92ae26d3…` and are corrected above.
- BUG-004/005/006 are **in scope** for ENG-201-01 mapping even when owned by later milestones; they are dispositioned here with ownership pointers, not omitted.
- BUG-002/003/010 rechecked against generation fencing and sequenced projection contracts (vg-204 fencing/causal evidence); ENG-201-04..06 remain re-verification tasks, not proof the protections are absent.
- BUG-004/005 were rechecked against executable implementations (quarantine/replay + GraphQL workload instrumentation) and existing VG-204/205 evidence; dispositions no longer claim those protections are outstanding.

## Commands

```text
git rev-parse origin/main
rg -n '127.0.0.1|0.0.0.0' observability/local/compose.yaml compose.yaml
sed -n '1,20p' services/operations-service/src/main/resources/db/migration/V4__add_tenant_and_station_id_width.sql
./mvnw -Dtest=TransactionCompletenessServiceTests,OcppMessageProcessorTests test
```

## Limits

- Does not close parent #3 or later milestone issues solely from this reconciliation.
- Engineering-complete dispositions for BUG-004/005/006 do **not** auto-close parent milestones #6/#7/#3.

## Tracker / exclusive-writer note

Shared `TASKS.csv` / `CHECKPOINT.md` / `EVIDENCE.md` updates are deferred while [#1181](https://github.com/Suthankan1/voltgrid/pull/1181) holds the exclusive tracker write set. This PR delivers unique ENG-201 evidence + OCPP tests only. Canonical ledger rows for ENG-201-01..03 will be reconciled after owner merges (or via the next authorized exclusive tracker update).
