# ENG-204-01 — Reconstruct outbox transaction contract

| Field | Value |
| --- | --- |
| Task | `ENG-204-01` / #604 |
| Parent | #6 (VG-204) |
| Audited baseline | `origin/main` `d4ab82d0bc30ad7a03e6d78f21e6f968443551ad` (Batch 008 / VG-203 complete via #1213–#1216) |
| Classification | VERIFY (credit existing Station outbox + Operations projection/idempotency) |
| Disposition | Reconstruct contract + failure-window matrix from source and re-run focused tests; no competing outbox redesign |

## Objective

Trace domain write → outbox insert → relay claim → Kafka publish → acknowledgement → consumer receipt/projection, document at-least-once semantics, and record which failure windows are proven locally.

## Existing implementation credited

| Layer | Source |
| --- | --- |
| Domain + outbox atomic write | `StationConnectivityService` / `StationLivenessService` (`@Transactional`) + `StationStatusOutboxWriter` |
| Outbox schema | Flyway `V9__create_outbox_events.sql` (+ `V14` retry/quarantine, `V57` same-aggregate claim) |
| Relay claim / publish / mark | `OutboxRelayService.relayNext()` — claim `FOR UPDATE SKIP LOCKED` (head-per-aggregate per ADR 0017), Kafka `send().get()`, then `markPublished` in same DB transaction |
| Consumer | `StationStatusChangedConsumer` → `ProjectingStationStatusChangedHandler` (`@Transactional` receipt `insertIfAbsent` + projection) |
| Kafka ack | `spring.kafka.listener.ack-mode=record`, `enable-auto-commit=false` |
| Ordering ADR | [ADR 0017](../../../adr/0017-same-aggregate-outbox-claim-ordering.md) |
| Reliability ADR | [ADR 0012](../../../adr/0012-distributed-reliability-ordering-and-fencing.md) (at-least-once; no exactly-once claim) |

**Claim vs lease naming:** There are no durable `lease_owner` / `lease_until` columns on `outbox_events`. “Claim” means a **transaction-scoped** `FOR UPDATE … SKIP LOCKED` row lock held only for the duration of `relayNext()`. Durable lease/fencing matrices belong to ENG-204-03.

**Historical credit:** `docs/audit/verification/vg-204/01-outbox-acknowledgement-recovery.md`, `07-fault-injection-matrix.md`; ENG-201-04 stale-offline outbox evidence.

## Sequence (happy path)

```text
Station worker                     PostgreSQL (Station)              Kafka                 Operations worker              PostgreSQL (Ops)
     |                                    |                            |                          |                              |
     |-- BEGIN TX ----------------------->|                            |                          |                              |
     |   mutate ChargingStation           |                            |                          |                              |
     |   insert outbox_events             |                            |                          |                              |
     |-- COMMIT ------------------------->|                            |                          |                              |
     |                                    |                            |                          |                              |
     |-- BEGIN relay TX ----------------->|                            |                          |                              |
     |   claim unpublished head           |                            |                          |                              |
     |   kafkaTemplate.send(...).get() ---|--------------------------->|                          |                              |
     |   markPublished + save             |                            |                          |                              |
     |-- COMMIT ------------------------->|                            |                          |                              |
     |                                    |                            |-- deliver -------------->|                              |
     |                                    |                            |                          |-- BEGIN TX ----------------->|
     |                                    |                            |                          |   insert receipt (unique)    |
     |                                    |                            |                          |   upsert projection          |
     |                                    |                            |                          |-- COMMIT ------------------>|
     |                                    |                            |<-- ack (record mode) -----|                              |
```

## Failure-window matrix

| # | Window | Expected invariant | Evidence (re-run on audited main) | Result |
| --- | --- | --- | --- | --- |
| 1 | Successful mutation | Committed station state + unpublished outbox row | `StationConnectivityOutboxIntegrationTests`, `StationLivenessOfflineOutboxIntegrationTests` | PASS (local) |
| 2 | Rolled-back mutation | No authoritative outbox / no status flip | Connectivity/Liveness offline outbox tests force outbox CHECK failure → station + outbox count zero | PASS (local) |
| 3 | Outbox insert failure | Dependent domain write rolls back (same TX) | Same CHECK-constraint rollback path | PASS (local) |
| 4 | Broker unavailable | Committed outbox remains unpublished; recovers after broker | `OutboxRelayServiceTests.shouldLeaveEventUnpublishedWhenKafkaSendFails`; `OutboxInfrastructureOutageRecoveryIntegrationTests.brokerPauseLeavesEventUnpublishedThenRecoversAfterUnpause` | PASS (local) |
| 5 | Relay interrupt before publish | Row stays unpublished / recoverable | Kafka send failure path leaves `published_at` null + records failure | PASS (local) |
| 6 | Publish then DB mark fails | Recoverable duplicate publish; retry budget not spent | `OutboxRelayIntegrationTests.shouldRedeliverTheSameEventAfterAcknowledgementAndDatabaseRollback`; `OutboxRelayServiceTests.shouldPropagatePersistenceFailureAfterAcknowledgementWithoutRecordingASendFailure`; peer recover in `OutboxMultiInstanceRelayOwnershipIntegrationTests` | PASS (local) |
| 7 | Consumer failure before commit | No durable receipt/projection; Kafka redelivery | Handler `@Transactional` + `ack-mode=record`; `StationStatusFailureE2EIntegrationTests` retry/DLT path; projection E2E duplicate delivery | PASS (local) |
| 8 | Consumer ack after successful TX | Ack cannot discard uncommitted projection (ack only after listener returns) | Config + handler transaction boundary; duplicate E2E; concurrent duplicate handler IT; cross-tenant receipt integrity E2E | PASS (local) |

**Not claimed:** Kafka exactly-once; production multi-AZ HA; physical process kill of JVM mid-broker-ack (simulated via DB rollback after send and broker pause fixtures).

## Commands

```sh
# Station — domain/outbox atomicity + relay contract
(cd services/station-service && ./mvnw -Dtest=\
StationConnectivityOutboxIntegrationTests,\
StationConnectivityOfflineOutboxIntegrationTests,\
StationLivenessOfflineOutboxIntegrationTests,\
OutboxRelayIntegrationTests,\
OutboxRelayServiceTests,\
OutboxInfrastructureOutageRecoveryIntegrationTests \
test)

# Operations — consumer receipt/projection + failure/redelivery
(cd services/operations-service && ./mvnw -Dtest=\
StationStatusProjectionE2EIntegrationTests,\
StationStatusFailureE2EIntegrationTests,\
ProjectingStationStatusChangedHandlerIntegrationTests,\
ProjectingStationStatusChangedHandlerConcurrencyIntegrationTests,\
StationStatusTenantReceiptIntegrityE2EIntegrationTests \
test)

# Station — multi-instance claim after ack/rollback (supplemental)
(cd services/station-service && ./mvnw -Dtest=OutboxMultiInstanceRelayOwnershipIntegrationTests test)
```

## Guarantees established

- At-least-once publication from durable outbox (DB commit precedes Kafka; mark-published after broker ack within relay TX).
- Domain state and outbox insert are atomic for connectivity/liveness status transitions.
- Duplicate Kafka deliveries are idempotent via `processed_event_receipts` unique insert in the same TX as projection mutation.
- Same-aggregate claim ordering is a related guarantee (ADR 0017); full multi-relay ordering belongs to ENG-204-02.

## Remaining limitations / follow-ons

- ENG-204-02…05: aggregate ordering, lease fencing, bounded retry, quarantine matrices (partially covered by existing suites; verify independently).
- ENG-204-06…11: consumer concurrency, stale timestamps, connection fencing, peer dispatch, outage matrix, replay safety.
- No production HA claim from local Testcontainers.
- Independent human review remains [B-GOV](../../../development/completion/BLOCKERS.md).

## Tested SHA / PR

| Field | Value |
| --- | --- |
| Tested software SHA | `8f1900ab4b79273ac619c229ba60ba4929f58323` (evidence commit; suites ran against main tree + this docs tip) |
| Delivery tip | `3dabbf7bd405d11fec93f067ce05cd14e0886a13` (signed) |
| Station suites | 15/0/0 core + 4/0/0 multi-instance ownership = **19/0/0** |
| Operations suites | 10/0/0 core + 2/0/0 concurrency/tenant = **12/0/0** |
| Artifacts | `/opt/cursor/artifacts/eng-204-01-station-outbox-contract.log`, `/opt/cursor/artifacts/eng-204-01-ops-consumer-contract.log` |
| PR | [#1217](https://github.com/Suthankan1/voltgrid/pull/1217) |
