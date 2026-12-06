# ENG-201-01 — VG-201 historical finding reconciliation

**Task:** ENG-201-01 / [#570](https://github.com/Suthankan1/voltgrid/issues/570)  
**Observation UTC:** 2026-12-06T05:50:00Z  
**Audited main:** `92ae26d3e81b3fb4468ea0365a5b9d1817d961e6`  
**Historical VG-201 baseline:** `docs/audit/verification/vg-201/` (commit `71307b68…`)  

## Acceptance

| Criterion | Result |
| --- | --- |
| Map BUG-001–BUG-011 (+ SEC-006, DATA-001/003 in #3 scope) | **PASS** — see matrix |
| Distinguish original #3 scope vs later milestones | **PASS** — follow-ups linked to VG-204/205/203 |

## Disposition matrix (current main)

| Finding | Current disposition | Current evidence / source | Follow-up |
| --- | --- | --- | --- |
| BUG-001 completeness overflow | **Verified resolved** on current main | `TransactionCompletenessService` truncates at `MAX_ENUMERATED_MISSING=10000` → `UNBOUNDED_SEQUENCE_GAP` (never COMPLETE); ingress `seqNo<=1_000_000`; tests `shouldBoundMissingSequences…`, `shouldNotHangOnExtremeSequenceNumber` | Historical partial risk closed by VG-205 fail-closed status |
| BUG-002 stale outbox | **Partially resolved** | Class `@Transactional` + outbox writer present; multi-instance fencing still ENG-201-04 / VG-204 | ENG-201-04, #6 |
| BUG-003 reconnect ownership | **Partially resolved** | Generation fencing / peer-session present; full rediscovery under ENG-201-05 | ENG-201-05, #6 |
| BUG-004 | **Not in original #3 BUG-001–011 table as separate VG-201 core row** | No BUG-004 row in `vg-201/02-finding-disposition.md` core matrix | Do not invent |
| BUG-005 | **Not present in VG-201 core matrix** | Same | Do not invent |
| BUG-006 | **Not present in VG-201 core matrix** | Same | Do not invent |
| BUG-007 port collision | **Verified resolved** | Compose Prometheus 9091 / gRPC 9090 separation (historical VG-201) | none for ENG-201 |
| BUG-008 connector monotonicity | **Partially resolved / revisit** | Stale older rejected; equal-timestamp contract re-verified under ENG-201-06 | ENG-201-06 |
| BUG-009 heartbeat offline→online | **Verified resolved** | Heartbeat transitions + outbox (historical + current connectivity path) | ENG-201-04 related |
| BUG-010 equal timestamp projection | **Partially resolved** | Arrival-order sensitivity → VG-204/Operations | #6 / ENG later |
| BUG-011 registration atomicity | **Partially resolved / revisit** | `@Transactional` historical; full rollback proof under ENG-201-07 | ENG-201-07 |
| SEC-006 bind addresses | **Partially resolved** | `compose.yaml` localhost; observability compose still broader | VG-203 / #5 |
| DATA-001 id width | **Partially resolved** | Station outbox 255; operations projection width follow-up | VG-205 / #7 |
| DATA-003 sequence index | **Verified resolved** | Flyway V13 composite index present | none |

## Commands

```text
git rev-parse origin/main
./mvnw -Dtest=TransactionCompletenessServiceTests,OcppMessageProcessorTests test
```

## Limits

- This task dispositions historical findings against current source/tests; it does not close parent #3 or external gates.
- BUG-004/005/006 are explicitly **not invented** — absent from VG-201 core disposition matrix.
