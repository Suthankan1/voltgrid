# ENG-204-06 — Verify consumer idempotency

| Field | Value |
| --- | --- |
| Task | `ENG-204-06` / #609 |
| Parent | #6 (VG-204) |
| Audited baseline | `origin/main` `cf4fd7fbe702f0b172d54ff702b9c89499d86160` (ENG-204-05 merge) |
| Classification | VERIFY (credit existing receipt uniqueness + same-TX projection; no new consumer path) |

## Objective

Deliver duplicate `StationStatusChanged` events concurrently and prove one authoritative projection transition and one durable receipt.

## Existing implementation credited

| Path | Mechanism |
| --- | --- |
| Receipt uniqueness | `processed_event_receipts.event_id` PRIMARY KEY (`V2`) |
| Atomic insert | `ProcessedEventReceiptRepository.insertIfAbsent` uses `INSERT ... ON CONFLICT (event_id) DO NOTHING` |
| Handler TX | `ProjectingStationStatusChangedHandler.handle` is `@Transactional`; receipt insert precedes projection mutation; duplicate (`insertIfAbsent == 0`) returns without a second projection write |
| Kafka consume | `enable-auto-commit=false`, `ack-mode=record`; handler completes before offset ack |
| Projection identity | `station_status_projections.last_event_id` unique index |

Historical: ADR 0012 §5; `docs/audit/verification/vg-204/02-…`.

## Acceptance matrix

| Criterion | Evidence | Result |
| --- | --- | --- |
| Concurrent duplicate delivery | Two threads call `handler.handle` for the same `eventId` after a shared start latch | PASS — `shouldProcessConcurrentDuplicateDeliveryOnlyOnce` |
| One receipt after concurrency | `receiptRepository.count() == 1` | PASS |
| One projection transition | `projectionRepository.count() == 1`; status `ONLINE`; `lastEventId` equals the duplicated event | PASS |
| Sequential Kafka redelivery | Same payload published twice, then a sentinel; sentinel wait proves the duplicate offset was consumed | PASS — `shouldProcessDuplicateKafkaDeliveryIdempotently` |
| Sequential handler replay | Immediate second `handle` of the same event | PASS — `shouldIgnoreImmediateDuplicateEvent` |
| Failed projection rolls back receipt | Oversized status aborts TX; receipt absent so redelivery can retry | PASS — `shouldRollbackReceiptWhenProjectionPersistenceFails` |
| Concurrency rerun stability | Same concurrent test executed five additional times | PASS — 5/5 BUILD SUCCESS |

## Not claimed

- Kafka exactly-once / transactional consume
- Dual Operations JVM consumer-group rebalance matrix (partition assignment remains serial per group; receipt uniqueness is the cross-instance fence)
- Stale or equal-timestamp ordering (ENG-204-07)
- Replay authorization matrix (ENG-204-11)

## Commands

```sh
(cd services/operations-service && ./mvnw -Dtest=\
ProjectingStationStatusChangedHandlerConcurrencyIntegrationTests,\
ProjectingStationStatusChangedHandlerIntegrationTests,\
StationStatusProjectionE2EIntegrationTests \
test)

# concurrency stability
for i in 1 2 3 4 5; do
  (cd services/operations-service && ./mvnw -q -Dtest=ProjectingStationStatusChangedHandlerConcurrencyIntegrationTests test)
done
```

## Tested SHA / PR

| Field | Value |
| --- | --- |
| Operations suites | Projection E2E 2/0/0; handler concurrency 1/0/0; handler 6/0/0 (**9/0/0**) |
| Concurrency reruns | 5/5 exit 0 |
| Artifacts | `/opt/cursor/artifacts/eng-204-06-ops-idempotency.log` |
| Tested SHA | `cf4fd7fbe702f0b172d54ff702b9c89499d86160` (current main; production sources unchanged) |
| PR | [#1222](https://github.com/Suthankan1/voltgrid/pull/1222) |
