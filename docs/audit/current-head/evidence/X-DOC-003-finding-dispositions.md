# X-DOC-003 — Historical audit finding dispositions

**Task:** X-DOC-003 / [#559](https://github.com/Suthankan1/voltgrid/issues/559)  
**Audited main (observation baseline):** `7f26cedb366e6e120d271f64e0e83811a495aaab`  
**Historical audit SHA (unchanged):** `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e` (2026-12-02)  
**Authoritative finding source:** [08-security-and-data-integrity.md](../08-security-and-data-integrity.md)  
**Machine-readable matrix:** [X-DOC-003-finding-dispositions.csv](X-DOC-003-finding-dispositions.csv)

## Scope

Enumerate every stable `F-*` finding from the 2026-12-02 security dossier, plus the residual risk-register rows in that document that are not aliased 1:1 to an `F-*` ID (`R-008`, `R-010`, `R-016`–`R-018`). Risk rows `R-001`–`R-007`, `R-009`, `R-011`–`R-015` map to the corresponding `F-*` findings and are not duplicated as separate disposition rows.

This is a disposition matrix, not a new vulnerability report. Historical severity/confidence are preserved. Raw observation logs under `_raw/` and the original OPEN dispositions in `08-…` are retained as historical baseline; current state lives here.

## Coverage

| Set | Count | Coverage |
| --- | ---: | --- |
| `F-*` findings in `08-security-and-data-integrity.md` | 15 | 15/15 rows in CSV |
| Non-aliased residual risk rows | 5 | 5/5 (`R-008`, `R-010`, `R-016`, `R-017`, `R-018`) |
| Total disposition rows | 20 | 20/20 |

## Disposition vocabulary

| Value | Meaning |
| --- | --- |
| `resolved_verified_within_scope` | Corrective work merged and re-verified at a stated SHA/tip; residual limitations recorded |
| `partially_reconciled` | Material progress; acceptance incomplete or follow-on task required |
| `partially_reconciled_externally_blocked` | Software path verified; production/external gate remains |
| `confirmed_open` / `confirmed_open_with_unknowns` | Still applicable; unknowns explicit |
| `externally_blocked` | Requires owner/provider action outside this batch |
| `environment_blocked` | (Reserved) local toolchain prevents re-proof; not used for these rows |
| `superseded` / `disproven` | Not used in this refresh |

## Summary by disposition

| Disposition | Findings / risks |
| --- | --- |
| `resolved_verified_within_scope` | F-CI-001, F-CI-002, F-CI-003, F-CI-004, F-SEC-001, F-SEC-002, F-DATA-001, F-FEAT-001, R-016 |
| `partially_reconciled` | F-GOV-001, F-GOV-002, F-GIT-001, F-DOC-001, R-010, R-017 |
| `partially_reconciled_externally_blocked` | F-SEC-003 |
| `confirmed_open_with_unknowns` | F-GIT-002 |
| `confirmed_open` | R-008 |
| `externally_blocked` | F-REL-001, R-018 |

## Cross-cutting issue-state discrepancies (not F-* IDs)

| Item | GitHub state (2026-12-04 observation) | Acceptance evidence |
| --- | --- | --- |
| #520 / B-SESSION | CLOSED | Software verified; production topology/restore still blocked |
| #527 / B-GOV | CLOSED | Ruleset active; zero required approving reviews; plan incomplete |
| #535 / B-FORK | CLOSED | Hosted fork proof missing; keep #555 OPEN |
| #555 | OPEN | Correct — awaits hosted fork isolation evidence |
| #556 / #557 | OPEN | Batch 004 tips MERGED; closure reconciliation for owner |
| #990 Operator org-picker | (tracked separately) | Not started in this batch; preserve if still applicable |

## What this does not claim

- Production readiness, penetration-test clearance, or commercial activation.
- Exhaustive force-push recovery (old/new OIDs remain UNKNOWN — Task 06).
- Remote branch deletion (Task 04 recommends only; Batch 005 is read-only for refs).
- Parent #64 acceptance.

## Validation

Deterministic check: every `## F-…` heading in `08-security-and-data-integrity.md` appears exactly once in the CSV `finding_id` column; residual `R-008`/`R-010`/`R-016`/`R-017`/`R-018` appear exactly once; no fabricated `resolved_*` without an evidence link.
