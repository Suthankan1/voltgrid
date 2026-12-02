# VG-205 — Restore/replay boot + retention safety tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#7](https://github.com/Suthankan1/voltgrid/issues/7) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #7 / #18).

Original cell [10-…](10-restore-replay-boot-and-retention-safety.md). Re-verifies application startup against a restored PostgreSQL snapshot containing unpublished outbox, scheduled relay publish to Kafka, and retention schedulers remaining off-by-default with dry-run-first. Adds a static Mac gate so those contracts cannot silently regress.

Dossier numbers `13` / `14` are reserved for open `#315` / `#326` tip residuals.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `37397b5b2f8367f2df2cafb2d704a677ac0fb700` (`#332` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Restore + replay boot | Seed unpublished outbox (relay off), reboot with scheduler on, Kafka consume | `OutboxRestoreReplayBootIntegrationTests.restoredUnpublishedOutboxIsPublishedOnScheduledBoot` |
| Retention off by default | `voltgrid.data-retention.enabled` / `purge-enabled` default `false` | `application.properties` + `StationDataRetentionScheduler` `@ConditionalOnProperty` |
| Dry-run first | Scheduler bean only when enabled; purge gated separately | `StationDataRetentionSchedulerDisabledByDefaultTests` |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=OutboxRestoreReplayBootIntegrationTests,StationDataRetentionSchedulerDisabledByDefaultTests,StationDataRetentionSchedulerIntegrationTests test

python3 tests/infrastructure/verify-vg205-restore-replay-contract.py
```

## Coordination

- Avoids `#308` OPS-01 UI, `#314`–`#316` / `#319` / `#321`–`#322` / `#324` / `#326`–`#327` / `#329`–`#331`.
- Avoids Worker A alert-delivery and Worker C IaC lanes.

## Not claimed

- Owner/counsel production purge activation (#18)
- Cross-service Ops projection E2E after Station restore
- Closure of #7 / #64 / #18
