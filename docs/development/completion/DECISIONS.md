# Decisions

| ID | Decision | Rationale |
|---|---|---|
| DEC-001 | Single canonical tracker | Prevent competing checkpoints. |
| DEC-002 | Preserve 595 IDs including 64 omitted X-* | Complete source coverage. |
| DEC-003 | Initial VERIFY, no blanket completion | Credit actual merged work only after evidence. |
| DEC-004 | One active task and PR | Avoid uncontrolled agent concurrency. |
| DEC-005 | Separate issue acceptance | Closed does not mean complete. |
| DEC-006 | No premature session-store selection | Evaluate topology, consistency, availability and cost. |
| DEC-007 | Select PostgreSQL for shared browser sessions | Row locks serialize refresh and revision checks protect updates. A separate durable grant lets logout invalidate access while refresh holds the envelope. Reuses private database operations at the cost of primary availability and sizing. [ADR 0018](../../adr/0018-multi-replica-browser-sessions.md) |

Record alternatives, evidence, date, owner and affected tasks for new decisions. Material architecture decisions belong in ADRs.
