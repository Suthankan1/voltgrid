# ENG-204-05 — Verify dead-letter/quarantine path

| Field | Value |
| --- | --- |
| Task | `ENG-204-05` / #608 |
| Parent | #6 (VG-204) |
| Audited baseline | `origin/main` `ff6690d161072eb037813c534bc6292dee8bf52c` (ENG-204-04 merge) |
| Classification | VERIFY (credit in-table outbox quarantine + consumer DLT fail-closed path; no unrestricted replay endpoint) |

## Objective

Prove invalid/poison events enter a durable terminal recovery path, DLT publication failure does not erase the original failure, tenant provenance is retained, unauthorized replay fails, and operator review/replay is audited.

## Existing implementation credited

| Path | Mechanism |
| --- | --- |
| Station outbox quarantine | `retry_count >= 5` remains in `outbox_events`; claim SQL excludes quarantined heads |
| Operator review/replay | GraphQL `requeueQuarantinedOutboxEvent` + `OutboxQuarantineReplayService`; audit `OUTBOX_EVENT_REQUEUED` / `OUTBOX_REQUEUE_DENIED` |
| Operations DLT | `DeadLetterPublishingRecoverer` to station-status DLT; `setFailIfSendResultIsError(true)` |
| Tenant receipt | Cross-tenant update throws non-retryable `IllegalArgumentException`; receipt insert rolls back |

Historical: `docs/audit/verification/vg-204/10-…`, `11-…`, `12-…`, `13-…`.

## Acceptance matrix

| Criterion | Evidence | Result |
| --- | --- | --- |
| Invalid/poison event enters terminal path | Malformed/processing failure → DLT; relay max retries → quarantine | PASS — `StationStatusFailureE2EIntegrationTests`; quarantine ITs |
| Poison does not indefinitely block unrelated work | Quarantined head fences **same aggregate only**; other aggregates remain claimable | PASS — `shouldBlockSameAggregateSuccessorWhileEarlierHeadIsQuarantined` |
| DLT publication failure does not erase original failure | Partition blocked until DLT send succeeds; no receipt | PASS — `shouldBlockPartitionUntilDeadLetterPublishSucceeds` |
| Poison recovers; trailing valid event progresses | After DLT recover | PASS — `shouldContinueProcessingAfterMalformedRecordIsDeadLettered` |
| Tenant provenance retained | Foreign event → DLT; existing tenant projection preserved; no receipt | PASS — `shouldPreserveTenantProjectionAndRouteForeignEventToDltWithoutReceipt` + handler IT |
| Unauthorized recovery fails | Non-admin replay denied and audited; quarantine uncleared | PASS — `nonAdminReplayIsDeniedAndAuditedWithoutClearingQuarantine` |
| Operator replay audited | Platform admin single-event replay writes audit | PASS — `platformAdminSingleEventReplayClearsQuarantineAndWritesAudit` |
| Duplicate quarantine attempts | Durable `retry_count >= 5`; claim remains excluded | PASS — `quarantinedStatePersistsAndBlocksClaimsUntilOperatorReplay` |
| Static contracts | Quarantine + DLT/receipt gates | PASS — both verifiers exit 0 |

Replay safety completeness (concurrent replay, revoked membership matrix) is deferred to ENG-204-11. This task covers operator authorization/audit for quarantine requeue and DLT fail-closed behaviour.

## Not claimed

- Unrestricted global administrative replay
- Full ENG-204-11 replay safety matrix
- Production DLT retention/ops runbooks beyond local fixtures

## Commands

```sh
python3 tests/infrastructure/verify-vg204-outbox-quarantine-contract.py
python3 tests/infrastructure/verify-vg204-dlt-receipt-integrity-contract.py

(cd services/station-service && ./mvnw -Dtest=\
OutboxQuarantineReplayIntegrationTests,\
OutboxBackoffAndQuarantineIntegrationTests,\
OutboxSameAggregateOrderingIntegrationTests \
test)

(cd services/operations-service && ./mvnw -Dtest=\
StationStatusDeadLetterRecoveryE2EIntegrationTests,\
StationStatusDeadLetterUnavailableE2EIntegrationTests,\
StationStatusTenantReceiptIntegrityE2EIntegrationTests,\
StationStatusFailureE2EIntegrationTests,\
ProjectingStationStatusChangedHandlerIntegrationTests \
test)
```

## Tested SHA / PR

| Field | Value |
| --- | --- |
| Station suites | QuarantineReplay 3/0/0; BackoffAndQuarantine 2/0/0; SameAggregateOrdering 2/0/0 (**7/0/0**) |
| Operations suites | DLT recovery 1/0/0; DLT unavailable 1/0/0; tenant receipt 1/0/0; failure E2E 2/0/0; handler 6/0/0 (**11/0/0**) |
| Static gates | quarantine contract exit 0; DLT/receipt integrity exit 0 |
| Artifacts | `/opt/cursor/artifacts/eng-204-05-station-quarantine.log`, `eng-204-05-ops-dlt.log`, `eng-204-05-handler.log` |
| Tested SHA | `ad88fb50b806c9cbe8e886cc5ae6d658d51911e3` (signed) |
| PR | [#1221](https://github.com/Suthankan1/voltgrid/pull/1221) |

