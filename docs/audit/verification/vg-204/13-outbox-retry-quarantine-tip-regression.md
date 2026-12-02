# VG-204 outbox retry / quarantine / replay — tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #6; #6 is closed).

Original cell [#187](https://github.com/Suthankan1/voltgrid/pull/187) / [10-…](10-outbox-retry-quarantine-replay.md). Re-verifies scheduler backoff, durable quarantine (`retry_count >= 5`), and authorized single-event replay on tip `104d7b79`. Adds a static Mac gate so claim SQL / replay audit contracts cannot silently regress.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `88dced17f2a667787bd6cb0afb2fc9eb8f460f9e` (`#320` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Scheduler backoff under broker pause | `OutboxRelayScheduler` + exponential `last_attempted_at` delay | `OutboxScheduledBackoffIntegrationTests` |
| Quarantine persistence | Claim SQL `retry_count < 5`; durable rows at `retry_count >= 5` | `OutboxQuarantineReplayIntegrationTests`, `OutboxBackoffAndQuarantineIntegrationTests` |
| Authorized single-event replay | `OutboxQuarantineReplayService` + GraphQL `requeueQuarantinedOutboxEvent` | success → `OUTBOX_EVENT_REQUEUED`; denial → `OUTBOX_REQUEUE_DENIED` |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=OutboxScheduledBackoffIntegrationTests,OutboxQuarantineReplayIntegrationTests,OutboxBackoffAndQuarantineIntegrationTests test

python3 tests/infrastructure/verify-vg204-outbox-quarantine-contract.py
```

## Not claimed

- Broader poison/DLT load campaigns
- Closure of #6 / #64
- Worker A dual-context / scheduled-drain lanes; Worker C BFF / `#319` malformed CALL
