# 16 — Task index, sizing and task-count guide

## Provisional task count

The current recovery package decomposes the existing scope into approximately **571 audit-first work items**.

| Backlog | Count | Coverage |
|---|---:|---|
| Engineering microtasks | 91 | VG-201 through VG-209 |
| Phase A–B product microtasks | 96 | 12 product capabilities |
| Phase C product microtasks | 88 | 11 product capabilities |
| Phase D product microtasks | 144 | 18 product capabilities |
| Phase E–F product microtasks | 88 | 11 product capabilities |
| Cross-cutting engineering tasks | 64 | Git, docs, backend, frontend, CI, security, infrastructure and release |
| **Total** | **571** | **9 engineering milestones + 52 product capabilities + cross-cutting work** |

These are provisional task rows. The local audit agent must validate the task count after reviewing source and may split, remove, supersede or add tasks. The final count must be reported from the actual backlog, not copied from this table.

## Stable task prefixes

- `ENG-201-*` through `ENG-209-*`: engineering milestones.
- `A-B-*`: Phase A and B product capabilities.
- `C-*`: Phase C driver/billing pilot.
- `D-*`: Phase D commercial expansion.
- `EF-*`: Phase E/F differentiation and advanced capabilities.
- `X-*`: cross-cutting engineering work.

## Task sizing

Target one independently verifiable change or one narrowly scoped audit action.

- **XS:** 15–30 minutes, e.g. inspect one exact workflow or add one focused assertion.
- **S:** 30–90 minutes, e.g. implement one invariant and focused test.
- **M:** 1–2 hours, e.g. one bounded API/persistence slice with integration coverage.
- **L:** more than 2 hours — must be split before implementation.

A task that requires multiple unrelated layers, several domain concepts, multiple migrations or a broad UI flow is not a microtask and must be split.

## Task record required fields

Every final task row must include:

- Stable ID.
- Parent issue and feature ID.
- One-sentence objective.
- Current evidence/gap.
- Exact target file(s) or audit path(s).
- Dependencies.
- Priority and risk.
- Implementation steps.
- Acceptance criteria.
- Exact tests and commands.
- Rollback/data considerations.
- External dependency/owner.
- Estimate.
- Status.
- Commit/PR/CI evidence.

## Audit-first interpretation

The existence of a row does not prove that work is missing.

For each row, the agent must select one of:

- IMPLEMENT — verified gap.
- VERIFY — existing implementation may be sufficient; evidence required.
- ALREADY_VERIFIED — current source and tests satisfy it.
- SPLIT — too large; create child tasks.
- SUPERSEDED — later work replaced it.
- DISPROVEN — concern not present.
- BLOCKED_EXTERNAL — requires an external owner.

## One-task execution rule

After the owner approves the refined backlog, execute one task at a time. Update the ledger and checkpoint before selecting the next task.

Do not batch 20 unrelated tasks into one PR. Do not start parallel agents. Do not merge without required checks and owner review.

## Completion reporting

At every checkpoint report:

- Total tasks.
- Ready.
- In progress.
- Blocked.
- Verified.
- Already verified.
- Superseded/disproven.
- Merged.
- Owner accepted.
- External gates open.

A task count is a planning/coordination metric, not a quality metric.
