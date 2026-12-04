# Decisions

| ID | Decision | Rationale |
|---|---|---|
| DEC-001 | Single canonical tracker | Prevent competing checkpoints. |
| DEC-002 | Preserve 595 IDs including 64 omitted X-* | Complete source coverage. |
| DEC-003 | Initial VERIFY, no blanket completion | Credit actual merged work only after evidence. |
| DEC-004 | One active task and PR | Avoid uncontrolled agent concurrency. Exact branch/commit/push/PR/merge rules: [SINGLE-AGENT-BRANCH-PROTOCOL.md](SINGLE-AGENT-BRANCH-PROTOCOL.md) (X-GIT-005 / #565). |
| DEC-005 | Separate issue acceptance | Closed does not mean complete. |
| DEC-006 | No premature session-store selection | Evaluate topology, consistency, availability and cost. |
| DEC-007 | Select PostgreSQL for shared browser sessions | Row locks serialize refresh and revision checks protect updates. A separate durable grant lets logout invalidate access while refresh holds the envelope. Reuses private database operations at the cost of primary availability and sizing. [ADR 0018](../../adr/0018-multi-replica-browser-sessions.md) |
| DEC-008 | End Batch 001 with #520 blocked on owner rollout evidence | On 2026-12-03 the Driver workflow closed #526 after the browser acceptance slices merged. The isolated PostgreSQL and Keycloak checks satisfy the #520 technical slices. The owner still needs to verify the production rollout and restore drill before #520 can close. [Batch evidence](EVIDENCE.md#batch-001-closeout) |
| DEC-009 | Reconcile Batch 002 at the final verified implementation merge | The delivery PRs merged and CI-012 passed exact-tree verification. Issue acceptance remains gated on the independent review required by the batch. Owner gates and fork evidence stay assigned to #520, #527 and #535. [Batch evidence](EVIDENCE.md#batch-002-closeout) |

Record alternatives, evidence, date, owner and affected tasks for new decisions. Material architecture decisions belong in ADRs.
