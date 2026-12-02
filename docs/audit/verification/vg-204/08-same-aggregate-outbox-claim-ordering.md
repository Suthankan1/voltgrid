# VG-204 Same-Aggregate Outbox Claim Ordering (BUG-006)

Evidence for residual BUG-006 under closed milestone [#6](https://github.com/Suthankan1/voltgrid/issues/6) / master [#64](https://github.com/Suthankan1/voltgrid/issues/64). ADR: [0017](../../../adr/0017-same-aggregate-outbox-claim-ordering.md).

## Gap closed

`findNextUnpublishedForUpdate` previously ordered solely by `created_at` with `FOR UPDATE SKIP LOCKED`. A peer relay could skip a locked E1 and claim E2 for the **same** `aggregate_id`, publishing out of order.

## Fix

- Claim only aggregate heads: `NOT EXISTS` earlier unpublished sibling on `(created_at, id)`.
- Retain `SKIP LOCKED` so other aggregates remain eligible.
- Partial index `idx_outbox_events_aggregate_unpublished` (`V57__outbox_same_aggregate_claim_ordering.sql`).

## Regression

`OutboxSameAggregateOrderingIntegrationTests`:

| Scenario | Expected |
|---|---|
| Hold lock on E1 (Station A); peer claims | Claims E3 (Station B), never E2 |
| After E1 published; next claim | Claims E2 |
| Quarantined E1 fences E2; E3 other aggregate | Claims E3; then empty until E1 requeued |

## Classification

| Item | Status |
|---|---|
| Same-aggregate SKIP LOCKED claim ordering | production-engineering complete (this slice) |
| Tip regression + static Mac gate | [14-same-aggregate-outbox-ordering-tip-regression.md](14-same-aggregate-outbox-ordering-tip-regression.md) |
| Broader VG-204 acceptance on #6 body (full fault matrix / DLT completeness) | partial — continue next slices |
