# VG-204 outbox failure/retry, quarantine persistence, and authorized replay

Evidence for VOL-71 residual under closed milestone [#6](https://github.com/Suthankan1/voltgrid/issues/6) / master [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Gaps closed

| Gap | Delivery |
|---|---|
| Natural scheduler backoff | `OutboxScheduledBackoffIntegrationTests` — live Kafka pause while `OutboxRelayScheduler` runs; failure/`retry_count` recorded; row stays unpublished through backoff; publishes after broker recover + backoff clear |
| Quarantine persistence | `OutboxQuarantineReplayIntegrationTests` — `retry_count >= 5` durable in `outbox_events`; claim SQL excludes quarantined heads |
| Authorized single-event replay + audit | `OutboxQuarantineReplayService` + GraphQL `requeueQuarantinedOutboxEvent`; success → `OUTBOX_EVENT_REQUEUED`; denial → `OUTBOX_REQUEUE_DENIED` |

## Classification

| Item | Status |
|---|---|
| Scheduler-driven failure/retry/backoff | production-engineering complete (this slice) |
| Quarantine persistence (in-table dead-letter) | production-engineering complete (this slice) |
| Operator single-event replay control plane | production-engineering complete (this slice) |
| Consumer Kafka DLT unavailable + tenant receipt integrity | closed in `11-dlt-unavailable-and-tenant-receipt-integrity.md` |

## Commands

```bash
cd services/station-service
./mvnw -Dtest=OutboxScheduledBackoffIntegrationTests,OutboxQuarantineReplayIntegrationTests test
```

## Tip follow-up

Post–residual-wave tip regression + static contract gate: [13-outbox-retry-quarantine-tip-regression.md](13-outbox-retry-quarantine-tip-regression.md).

Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6), [#64](https://github.com/Suthankan1/voltgrid/issues/64).
