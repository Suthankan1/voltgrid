# ENG-204-04 — Verify bounded retry policy

| Field | Value |
| --- | --- |
| Task | `ENG-204-04` / #607 |
| Parent | #6 (VG-204) |
| Audited baseline | `origin/main` `5394e925a826a365c1e2f37b481e2f67a73044d9` (ENG-204-03 merge) |
| Classification | VERIFY (credit existing backoff/quarantine/consumer retry; no new retry loop) |

## Objective

Prove retries are bounded at the outbox relay and Operations consumer, with backoff, terminal quarantine, and queue progress after a poison event.

## Retry inventory

| Layer | Mechanism | Bounds |
| --- | --- | --- |
| Station outbox relay | `recordFailure` increments durable `retry_count`; claim requires `retry_count < 5` | Max **5** attempts before quarantine |
| Station backoff | `last_attempted_at + (2^(retry_count-1) * 500ms) <= NOW()` | Initial **500ms**; exponential; no jitter |
| Station publish wait | `voltgrid.kafka.outbox.publish-timeout=5s` | Bounded send wait |
| Kafka producer | `acks=all`, `enable.idempotence=true` | Producer-side retries remain bounded by publish timeout + relay failure recording |
| Operations consumer | `FixedBackOff(500ms, max-retries=2)` then DLT | `IllegalArgumentException` non-retryable |
| DLT publish failure | `setFailIfSendResultIsError(true)` | Does not ack away the original failure (ENG-204-05) |

**Nested retry note:** Relay timeout → `recordFailure` → durable backoff. Consumer retries are independent of relay `retry_count`. No unlimited in-memory retry loop.

## Acceptance matrix

| Criterion | Evidence | Result |
| --- | --- | --- |
| Max attempts | Claim SQL `retry_count < 5`; after 5 failures row not claimable | PASS — `shouldQuarantinePoisonEventWhenMaxRetriesExceededAndAllowReplay` |
| Initial / exponential backoff | Immediate poll after failure 1 returns empty | PASS — `shouldEnforceBackoffBeforeRetryingFailedEvent` |
| Scheduler honours backoff under broker pause | Live Kafka pause + scheduled relay | PASS — `OutboxScheduledBackoffIntegrationTests` |
| Terminal state persisted | `retry_count >= 5` unpublished row | PASS — quarantine integration tests |
| Queue progress after poison | Other aggregates remain claimable while quarantined head fences same aggregate (ENG-204-02 / ADR 0017) | PASS — `shouldBlockSameAggregateSuccessorWhileEarlierHeadIsQuarantined` |
| Transient relay failure | Kafka send fail leaves unpublished + records failure | PASS — `OutboxRelayServiceTests` |
| Consumer bounded retry then DLT | Processing failure retries twice then DLT | PASS — `StationStatusFailureE2EIntegrationTests` |
| Static contract | Retry bound + backoff formula + consumer max-retries | PASS — `verify-vg204-outbox-retry-contract.py` + existing quarantine gate |

## Queue progress after poison

A quarantined head **pauses later events for that aggregate only**. Unrelated aggregates continue under `SKIP LOCKED`. This is intentional causal safety (ADR 0017), not silent discard.

## Not claimed

- Jitter (not implemented)
- Infinite recovery without operator requeue (quarantine is the terminal claim state until authorized replay)
- Exactly-once
- Full DLT/quarantine operator matrix (ENG-204-05)

## Commands

```sh
python3 tests/infrastructure/verify-vg204-outbox-retry-contract.py
python3 tests/infrastructure/verify-vg204-outbox-quarantine-contract.py

(cd services/station-service && ./mvnw -Dtest=\
OutboxBackoffAndQuarantineIntegrationTests,\
OutboxScheduledBackoffIntegrationTests,\
OutboxRelayServiceTests,\
OutboxSameAggregateOrderingIntegrationTests,\
OutboxQuarantineReplayIntegrationTests \
test)

(cd services/operations-service && ./mvnw -Dtest=StationStatusFailureE2EIntegrationTests test)
```

## Historical credit

`docs/audit/verification/vg-204/10-outbox-retry-quarantine-replay.md`, `13-outbox-retry-quarantine-tip-regression.md`.

## Tested SHA / PR

| Field | Value |
| --- | --- |
| Station suites | BackoffAndQuarantine 2/0/0; ScheduledBackoff 1/0/0; RelayService 4/0/0; SameAggregateOrdering 2/0/0; QuarantineReplay 3/0/0 (**12/0/0**) |
| Operations suites | StationStatusFailureE2E 2/0/0 |
| Static gates | retry contract exit 0; quarantine contract exit 0 |
| Artifacts | `/opt/cursor/artifacts/eng-204-04-station-retry.log`, `eng-204-04-ops-retry.log`, `eng-204-04-quarantine.log`, `eng-204-04-retry-gate.log` |
| Tested SHA | `6a2a267642b7f455dffe0aed7e3aecc81c8a3d4b` (signed) |
| Hosted CI first attempt | RC run [50729066602](https://github.com/Suthankan1/voltgrid/actions/runs/50729066602) failed membership fixture **build** on Maven Central `429 Too Many Requests` (`spring-boot-starter-parent:4.1.3`). Unrelated to this VERIFY delivery; retriggered. |
| PR | [#1220](https://github.com/Suthankan1/voltgrid/pull/1220) |

