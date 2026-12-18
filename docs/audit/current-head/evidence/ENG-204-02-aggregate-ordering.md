# ENG-204-02 — Verify aggregate ordering

| Field | Value |
| --- | --- |
| Task | `ENG-204-02` / #605 |
| Parent | #6 (VG-204) |
| Audited baseline | `origin/main` `0f5b3870cc094d0bf721a05bd8f8731c6c42aade` (ENG-204-01 merge) |
| Classification | VERIFY (credit ADR 0017 + `V57` + existing ITs; no competing claim redesign) |

## Objective

Prove same-aggregate events preserve causal order across concurrent relay instances without globally serializing unrelated aggregates.

## Existing implementation credited

| Piece | Location |
| --- | --- |
| Head-of-aggregate claim | `OutboxEventRepository.findNextUnpublishedForUpdate` — `NOT EXISTS` earlier unpublished sibling on `(created_at ASC, id ASC)` + `FOR UPDATE OF e SKIP LOCKED LIMIT 1` |
| Partial index | `V57__outbox_same_aggregate_claim_ordering.sql` → `idx_outbox_events_aggregate_unpublished` |
| ADR | [0017](../../../adr/0017-same-aggregate-outbox-claim-ordering.md) |
| Historical | `docs/audit/verification/vg-204/08-same-aggregate-outbox-claim-ordering.md`, `14-same-aggregate-outbox-ordering-tip-regression.md` |
| Kafka key | Publish uses `aggregateId` (stationId) as partition key — preserves order **after** produce; claim fence prevents out-of-order produce |

## Acceptance matrix

| Criterion | Mechanism | Evidence | Result |
| --- | --- | --- | --- |
| Two consecutive events same aggregate | Later sibling not claimable while earlier unpublished | `OutboxSameAggregateOrderingIntegrationTests.shouldNotClaimLaterSameAggregateEventWhileEarlierSiblingIsLocked` | PASS (local) |
| Concurrent different aggregates | SKIP LOCKED allows other aggregate progress | Same IT claims Station B while Station A head locked; `OutboxClaimConcurrencyIntegrationTests` | PASS (local) |
| Quarantined / backoff head fences successors | Sibling check includes all unpublished earlier rows | `shouldBlockSameAggregateSuccessorWhileEarlierHeadIsQuarantined` | PASS (local) |
| Equal timestamps | Tie-break `id ASC` in claim ORDER BY / sibling predicate | Claim SQL `(created_at, id)` | PASS (source + static gate) |
| Static contract cannot silently regress | Verifier asserts claim SQL + V57 index | `python3 tests/infrastructure/verify-vg204-same-aggregate-ordering-contract.py` | PASS (exit 0) |
| Consumer projection ordering | Sequence fencing (complementary) | `StationStatusCausalOrderingIntegrationTests` | PASS (local) |
| Scheduled multi-instance relay | Concurrent schedulers respect claim fence | `OutboxMultiInstanceScheduledRelayIntegrationTests` | PASS (local) |

## Throughput trade-off

Quarantined or slow head pauses **that aggregate only**. Unrelated aggregates remain claimable under `SKIP LOCKED`. Global single-writer relay was rejected (ADR 0017).

## Not claimed

- Global total order across aggregates
- Kafka exactly-once
- Durable lease_owner columns (ENG-204-03)
- Production multi-AZ HA

## Commands

```sh
python3 tests/infrastructure/verify-vg204-same-aggregate-ordering-contract.py

(cd services/station-service && ./mvnw -Dtest=\
OutboxSameAggregateOrderingIntegrationTests,\
OutboxClaimConcurrencyIntegrationTests,\
OutboxMultiInstanceScheduledRelayIntegrationTests \
test)

(cd services/operations-service && ./mvnw -Dtest=StationStatusCausalOrderingIntegrationTests test)
```

## Tested SHA / PR

| Field | Value |
| --- | --- |
| Station suites | OutboxSameAggregateOrdering 2/0/0; ClaimConcurrency 1/0/0; MultiInstanceScheduledRelay 4/0/0 (**7/0/0**) |
| Operations suites | StationStatusCausalOrdering 3/0/0 |
| Static gate | `verify-vg204-same-aggregate-ordering-contract.py` exit 0 |
| Artifacts | `/opt/cursor/artifacts/eng-204-02-station-ordering.log`, `eng-204-02-ops-causal.log`, `eng-204-02-static-gate.log` |
| Tested SHA | `eac95418c6a6a707517188c07eeb3e75109c79cd` (signed) |
| PR | [#1218](https://github.com/Suthankan1/voltgrid/pull/1218) |

