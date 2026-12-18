# ENG-204-03 — Verify relay lease/fencing

| Field | Value |
| --- | --- |
| Task | `ENG-204-03` / #606 |
| Parent | #6 (VG-204) |
| Audited baseline | `origin/main` `e0147a1e4731a7ac16d72e301c8be67294d4d02f` (ENG-204-02 merge) |
| Classification | VERIFY (TX-scoped SKIP LOCKED ownership; **no durable lease columns**) |

## Objective

Prove exclusive outbox claim across independent Station instances, recovery after lock release / post-ack DB rollback, and that a stale claim cannot overwrite a newer ownership state.

## Design clarification (lease vs claim)

| Term in backlog | Actual mechanism |
| --- | --- |
| Lease / ownership | PostgreSQL row lock from `FOR UPDATE … SKIP LOCKED` held only for the `OutboxRelayService.relayNext()` `@Transactional` boundary |
| Lease expiry | Transaction commit/rollback or connection/context shutdown releasing the lock |
| Stale worker fencing | Mark-published runs in the **same** DB transaction as the claim; post-Kafka DB failure rolls back the claim so a peer can reclaim (at-least-once duplicate publish possible) |

There are **no** `lease_owner` / `lease_until` columns on `outbox_events`. Introducing durable leases was rejected unless a measured gap appears (ADR 0017 / ENG-204-01 inventory).

## Acceptance matrix

| Criterion | Evidence | Result |
| --- | --- | --- |
| Exclusive claim of same pending record | Instance A holds claim TX → B cannot claim/publish that row | PASS — `peerClaimsDifferentEventWhileOtherInstanceHoldsExclusiveRowLock` |
| Concurrent distinct events | A and B publish different rows without silent loss | PASS — `concurrentIndependentRelaysPublishDistinctEventsWithoutSilentLoss` |
| Recovery after “lease” release | Shutdown releases lock; peer claims | PASS — `shuttingDownInstanceReleasesLocksSoPeerCanClaim` |
| Stale mark after publish+DB fail | Peer reclaims; Kafka may retain duplicate offsets | PASS — `peerRecoversCommittedEventAfterSiblingAckThenDatabaseRollback` + `OutboxRelayIntegrationTests` |
| Scheduled multi-instance | Concurrent scheduled relays | PASS — `OutboxMultiInstanceScheduledRelayIntegrationTests` 4/0/0 |
| Static contract | No durable lease fields; claim + markPublished TX invariants | PASS — `verify-vg204-relay-fencing-contract.py` exit 0 |

## Guarantees / non-guarantees

- **Guaranteed:** exclusive in-progress claim; peer recovery after lock release; at-least-once republication when mark-published fails after broker ack.
- **Not claimed:** durable time-based leases; Kafka exactly-once; fencing of broker publication itself across the publish→mark window (downstream idempotency covers duplicates).

## Commands

```sh
python3 tests/infrastructure/verify-vg204-relay-fencing-contract.py

(cd services/station-service && ./mvnw -Dtest=\
OutboxMultiInstanceRelayOwnershipIntegrationTests,\
OutboxMultiInstanceScheduledRelayIntegrationTests,\
OutboxRelayIntegrationTests,\
OutboxClaimConcurrencyIntegrationTests \
test)
```

## Historical credit

`docs/audit/verification/vg-204/04-multi-instance-relay-ownership.md`, `09-scheduled-multi-instance-relay.md`.

## Tested SHA / PR

| Field | Value |
| --- | --- |
| Station suites | MultiInstanceOwnership 4/0/0; ScheduledRelay 4/0/0; RelayIntegration 2/0/0; ClaimConcurrency 1/0/0 (**11/0/0**) |
| Static gate | `verify-vg204-relay-fencing-contract.py` exit 0 |
| Artifacts | `/opt/cursor/artifacts/eng-204-03-station-fencing.log`, `eng-204-03-static-gate.log` |
| Tested SHA | `3084c287e7144ecb793ee86df891db0edf0bf69a` (signed) |
| PR | [#1219](https://github.com/Suthankan1/voltgrid/pull/1219) |

