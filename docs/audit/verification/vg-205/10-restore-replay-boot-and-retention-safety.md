# VG-205 — Restore/replay boot drill and retention safety

- **Refs**: [#7](https://github.com/Suthankan1/voltgrid/issues/7), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #7 / #18)
- **Base**: main after #189 (`1e02cb9`)

## Change

| Item | Delivery |
|---|---|
| Restore + replay boot | `OutboxRestoreReplayBootIntegrationTests` seeds a station + unpublished outbox as a restored snapshot (relay off), then reboots with scheduled relay on and asserts Kafka publish + readable station. |
| Retention scheduler safety | `StationDataRetentionScheduler` / `OperationsDataRetentionScheduler` gated by `voltgrid.data-retention.enabled` (default `false`). |
| Dry-run first | Even when the scheduler is enabled, `purge-enabled` defaults `false` so passes only dry-run count operational outbox/receipts. |
| Scope limit | Operational tables only (`outbox_events`, `processed_event_receipts`). No audit, membership, credential, or personal-data purge paths. |

## Defaults

```
voltgrid.data-retention.enabled=false
voltgrid.data-retention.purge-enabled=false
voltgrid.data-retention.outbox-retention=30d   # station
voltgrid.data-retention.receipt-retention=90d # operations
```

Production purge activation still requires owner-approved retention policy and ADM-02 counsel gates.

## Tests

```bash
cd services/station-service
./mvnw -Dtest=OutboxRestoreReplayBootIntegrationTests,StationDataRetentionSchedulerIntegrationTests,StationDataRetentionSchedulerDisabledByDefaultTests,StationDataRetentionSchedulerPurgeIntegrationTests,StationDataRetentionIntegrationTests test

cd ../operations-service
./mvnw -Dtest=OperationsDataRetentionSchedulerIntegrationTests,OperationsDataRetentionSchedulerDisabledByDefaultTests,OperationsDataRetentionIntegrationTests test
```

## Not claimed

- Owner-approved production retention activation or counsel PDPA sign-off (#18).
- Cross-service Operations projection E2E after Station restore (tenant-preserving projection already covered under VG-204).
- Closure of #7 / #64 / #18.

Tip regression after residual wave: [15-restore-replay-boot-tip-regression.md](15-restore-replay-boot-tip-regression.md).
