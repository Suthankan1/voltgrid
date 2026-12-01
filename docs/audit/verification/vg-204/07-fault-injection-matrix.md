# VG-204 fault-injection matrix

Dated 2026-12-01 (Asia/Colombo). Consolidates local evidence for VG-204 acceptance cells after PRs #123/#124 and the membership/outage residual slice. Reuses acknowledgement-recovery coverage; does not reopen [#6](https://github.com/Suthankan1/voltgrid/issues/6).

| Cell | Evidence | Status |
| --- | --- | --- |
| Ack-before-commit / post-ack DB rollback | `OutboxRelayIntegrationTests` + `01-outbox-acknowledgement-recovery.md` | VERIFIED |
| Dual-context exclusive claim / peer recover | `OutboxMultiInstanceRelayOwnershipIntegrationTests` + `04-…` (#123) | VERIFIED |
| Broker pause then recover | `OutboxInfrastructureOutageRecoveryIntegrationTests.brokerPauseLeavesEventUnpublishedThenRecoversAfterUnpause` — pause Kafka, `relayNext` false, row unpublished with retry; unpause + clear backoff; publish once | VERIFIED (1/1) |
| Database pause during claim | Live `docker pause` of PostgreSQL while Hikari holds a pool leaves the Spring context unable to recover cleanly in-process | NOT LOCALLY STABLE — covered instead by post-ack DB reject trigger and transactional rollback paths in `OutboxRelayIntegrationTests` |
| Duplicates / idempotent consume | `StationStatusProjectionE2EIntegrationTests`, receipt handlers | VERIFIED |
| Reorder / equal timestamps / legacy | `StationStatusCausalOrderingIntegrationTests` + `02-…` | VERIFIED |
| Poison quarantine + requeue | `OutboxBackoffAndQuarantineIntegrationTests` | VERIFIED |
| Natural scheduler backoff under broker pause | `OutboxScheduledBackoffIntegrationTests` + `10-…` | VERIFIED |
| Quarantine persistence + authorized single-event replay | `OutboxQuarantineReplayIntegrationTests` + GraphQL `requeueQuarantinedOutboxEvent` | VERIFIED |
| Malformed → DLT, processing continues | `StationStatusDeadLetterRecoveryE2EIntegrationTests` | VERIFIED |
| DLT unavailable / DLT publish failure | `StationStatusDeadLetterUnavailableE2EIntegrationTests` + `11-…` — fail-closed until DLT publish succeeds | VERIFIED |
| Tenant-preserving projection replay | Cross-tenant throws → DLT without receipt; same-tenant replay applies (`ProjectingStationStatusChangedHandlerIntegrationTests`, `StationStatusTenantReceiptIntegrityE2EIntegrationTests`, `11-…`) | VERIFIED |
| Dual-context connection fencing | `DualContextStationConnectionFencingIntegrationTests` + `05-…` (#124) | VERIFIED |
| Membership revoke/downgrade across instances | `DualContextMembershipRevocationIntegrationTests` + `06-…` | VERIFIED |
| Shared multi-replica BFF sessions | In-process session store (ADR/VG-202) | DESIGN-BLOCKED |
| Operator quarantine runbook control plane | GraphQL `requeueQuarantinedOutboxEvent` + audit (`10-…`) | VERIFIED |

## Broker outage command

```bash
cd services/station-service
./mvnw -Dtest=OutboxInfrastructureOutageRecoveryIntegrationTests test
# Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
```

## Operator notes (unchanged from `02-…`)

- Quarantined rows: `retry_count >= 5 AND published_at IS NULL`.
- Safe replay helper: `OutboxRelayService.requeueQuarantinedEvents()`.
- After broker outage, clear backoff (`retry_count`/`last_attempted_at`) only after confirming the broker is healthy.
