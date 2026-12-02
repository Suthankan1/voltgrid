# VG-205 — Release-freeze restore + replay drill (executed)

- **Refs**: [#7](https://github.com/Suthankan1/voltgrid/issues/7), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (non-closing; do not reopen #7 / #18)
- **Main tip at evidence**: `f4ef4149` (`f4ef41499fe35a188b048520ed9269ef5a3ffcef`) — post `#304`; software under test unchanged from `6c8903be` (`#301`–`#303`); `#304` docs-only
- **When**: 2026-12-02 10:07 Asia/Colombo (2026-12-02T04:37Z UTC)
- **Machine**: local Mac — OpenJDK **25.0.4.1**, Testcontainers `postgres:18.6` + `apache/kafka:4.2.1`

Closes the **Mac-executable** portion of the residual inventory row “release-freeze restore drill”. Owner-signed freeze gates, production backup ownership, and purge-after-restore counsel decisions remain **OPEN**.

## Purpose

Give release operators a single tip-SHA evidence cell that re-runs the application restore→replay boot already on main (`#190`) and points at the offline PostgreSQL dump/restore lab script — without re-implementing those cells or enabling retention purge.

Companion software dossier: [10-restore-replay-boot-and-retention-safety.md](10-restore-replay-boot-and-retention-safety.md).  
DB dump/restore lab: [04-station-and-authorization-restore.md](04-station-and-authorization-restore.md).  
Owner/counsel purge posture: [11-owner-counsel-retention-purge-policy-posture.md](11-owner-counsel-retention-purge-policy-posture.md) (`#304`).

## Release-freeze Mac checklist

Record tip SHA, then run in order. Do **not** set `DATA_RETENTION_PURGE_ENABLED=true`.

```bash
TIP=$(git rev-parse HEAD)

# 1) Application restore + scheduled outbox replay boot (Station)
cd services/station-service
./mvnw -Dtest=OutboxRestoreReplayBootIntegrationTests test

# 2) Retention remains fail-closed on the same tip (regression)
./mvnw -Dtest=StationDataRetentionSchedulerDisabledByDefaultTests,StationDataRetentionSchedulerIntegrationTests test
cd ../operations-service
./mvnw -Dtest=OperationsDataRetentionSchedulerDisabledByDefaultTests,OperationsDataRetentionSchedulerIntegrationTests test

# 3) Optional offline pg_dump / pg_restore lab (Docker; no published ports)
cd ../..
./integration-tests/postgresql-restore/run.sh
```

Wrapper (this dossier): [scripts/run-release-freeze-restore-drill.sh](scripts/run-release-freeze-restore-drill.sh) — steps 1–2 only (Testcontainers); step 3 stays optional/manual.

## Executed results (this tip)

| Cell | Command | Result |
| --- | --- | --- |
| Restore + replay boot | `OutboxRestoreReplayBootIntegrationTests` | **Pass** — Tests run: **1**, Failures: **0**, Errors: **0**, Skipped: **0** (~11.1 s) |
| Station retention defaults | `StationDataRetentionSchedulerDisabledByDefaultTests` + `…IntegrationTests` | **Pass** — 1 + 1 |
| Operations retention defaults | `OperationsDataRetentionSchedulerDisabledByDefaultTests` + `…IntegrationTests` | **Pass** — 1 + 1 |

Surefire artifacts (local, not committed):

- `services/station-service/target/surefire-reports/TEST-com.voltgrid.station.messaging.outbox.OutboxRestoreReplayBootIntegrationTests.xml`
- `services/station-service/target/surefire-reports/TEST-com.voltgrid.station.application.StationDataRetentionSchedulerDisabledByDefaultTests.xml`
- `services/station-service/target/surefire-reports/TEST-com.voltgrid.station.application.StationDataRetentionSchedulerIntegrationTests.xml`
- `services/operations-service/target/surefire-reports/TEST-com.voltgrid.operations.application.OperationsDataRetentionSchedulerDisabledByDefaultTests.xml`
- `services/operations-service/target/surefire-reports/TEST-com.voltgrid.operations.application.OperationsDataRetentionSchedulerIntegrationTests.xml`

What the boot IT proves on tip: a seeded “restored” Postgres snapshot with a station row + unpublished outbox event boots with scheduled relay on, publishes to Kafka topic `voltgrid.station-status-changed.v1`, and the station remains readable. Retention schedulers stay off / dry-run-only unless explicitly enabled in tests.

## Still OPEN (not this PR)

| Item | Owner |
| --- | --- |
| Owner-signed release-freeze attestation for a named build | Owner / release engineer |
| Production backup/restore ownership + RPO/RTO targets | Ops |
| Representative-volume restore timings beyond lab fixtures | Ops |
| Purge-enabled restore drill after counsel policy | Owner + counsel (see ADM-02 / retention posture) |
| Cross-service Operations projection E2E after Station restore | Already partially covered under VG-204; full freeze claim deferred |

## Coordination

- **Does not** touch IdP HTTPS egress / `#trivy:ignore:AVD-AWS-0104` (Worker C infra lane).
- **Does not** duplicate `#304` owner/counsel retention posture docs.
- **Does not** touch `#305` VG-207 paging inventory.
- GraphQL gates remain **DISABLED**; no schema edits.

## Not claimed

- Closure of #7 / #18 / #64
- Production backup cutover or live AWS restore
- Enabling `voltgrid.data-retention.purge-enabled`
- Pen-test / 5k load / G1–G8 (VG-209)
- Commercial readiness
