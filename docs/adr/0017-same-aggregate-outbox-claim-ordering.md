# ADR 0017: Same-Aggregate Outbox Claim Ordering Under SKIP LOCKED

## Status

Accepted

## Context

Station Service relays unpublished `outbox_events` with:

```sql
SELECT ... FOR UPDATE SKIP LOCKED LIMIT 1
```

`SKIP LOCKED` is required so multiple relay instances can claim disjoint rows without blocking. Ordering by `created_at` alone is not enough: while instance A holds a row lock on event E1 for station A, instance B skips that locked row and can claim E2 for the **same** aggregate. Publishing E2 before E1 violates per-aggregate causal order (BUG-006 / VG-204 residual).

Kafka partition keys by `stationId` preserve order **after** produce. They cannot repair out-of-order claims that already crossed the producer boundary from concurrent relays.

Consumer-side sequence fencing (ADR 0012) discards stale projections but must not be the only defence: drivers and operators still observe incorrect intermediate states when ONLINE/OFFLINE flip order is inverted.

## Decision

Claim only the **head** unpublished event per aggregate:

1. Keep `FOR UPDATE SKIP LOCKED` for multi-instance progress across aggregates.
2. Exclude a candidate row when any earlier unpublished sibling exists for the same `aggregate_id`, ordered by `(created_at ASC, id ASC)`.
3. Evaluate that sibling check against **all** unpublished earlier rows (including rows in backoff or quarantine). Same-aggregate successors stay blocked until the earlier row is published or intentionally requeued/resolved.
4. Add a partial index on `(aggregate_id, created_at, id) WHERE published_at IS NULL` so the sibling probe stays cheap.
5. Do **not** introduce Redis, external leases, or single-writer election unless a measured gap proves the DB-backed head claim insufficient.

## Consequences

### Positive

- Concurrent relays cannot claim E2 for station A while E1 remains unpublished.
- Events for other aggregates (E3 for station B) remain claimable while E1 is locked — no global head-of-line block.
- Ordering is enforced at the durable source of truth without new infrastructure.

### Negative

- A quarantined or long-backoff head event pauses later events for **that aggregate only** until operator replay or successful publish. This is intentional causal safety; cross-aggregate throughput is preserved.
- Claim SQL is slightly more expensive; mitigated by the partial aggregate index.

## Alternatives considered

| Alternative | Why rejected |
|---|---|
| Single global relay instance | Breaks multi-instance ownership goals already evidenced under VG-204 |
| Redis / lease per aggregate | Extra moving part; not required once DB head claim is correct |
| Rely only on Kafka keys + consumer sequence discard | Does not prevent incorrect intermediate projection transitions |
| `FOR UPDATE` without `SKIP LOCKED` | Serializes all relays behind one lock wait; collapses multi-instance throughput |
