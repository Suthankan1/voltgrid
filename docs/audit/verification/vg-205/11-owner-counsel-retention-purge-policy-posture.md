# VG-205 — Owner/counsel retention purge policy posture

Dated 2026-12-02 (Asia/Colombo). Programme tracking Refs [#7](https://github.com/Suthankan1/voltgrid/issues/7), [#18](https://github.com/Suthankan1/voltgrid/issues/18), and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only — do **not** reopen #7 / #18 or claim PDPA / commercial closure.

Closes the **engineering inventory** portion of the residual checklist row “Owner/counsel data-retention purge policy”. Owner schedule approval and counsel PDPA sign-off remain **OPEN**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `6c8903beab0f69896970029e0e8dc3d46467c7af` (post `#301`–`#303`) |
| Related software cell | [10-restore-replay-boot-and-retention-safety.md](10-restore-replay-boot-and-retention-safety.md) (`#190`) |
| Field inventory | [data-processing-inventory.md](../../../compliance/data-processing-inventory.md) |
| Counsel gates | [external-counsel-gates.md](../../../compliance/external-counsel-gates.md) |

## What is already fail-closed on main

| Control | Default | Evidence |
| --- | --- | --- |
| Retention schedulers | `voltgrid.data-retention.enabled=false` | Station + Operations schedulers |
| Destructive purge | `voltgrid.data-retention.purge-enabled=false` (dry-run counts only) | `StationDataRetentionScheduler*`, `OperationsDataRetentionScheduler*` |
| Operational scope only | `outbox_events`, `processed_event_receipts` | No membership / audit / credential / token purge paths |
| Personal-data purge APIs | **Absent** | No export/deletion workflow implementation |
| Commercial activation | Unwired / counsel-gated | `CommercialActivationGate` not on HTTP/GraphQL/OCPP paths |

Mac regression (dry-run / disabled defaults — already in `10-…`):

```bash
cd services/station-service
./mvnw -Dtest=StationDataRetentionSchedulerIntegrationTests,StationDataRetentionSchedulerDisabledByDefaultTests,StationDataRetentionSchedulerPurgeIntegrationTests test

cd ../operations-service
./mvnw -Dtest=OperationsDataRetentionSchedulerIntegrationTests,OperationsDataRetentionSchedulerDisabledByDefaultTests test
```

## Owner + counsel decisions still required (OPEN)

| Decision | Owner | Blocks |
| --- | --- | --- |
| Retention schedule (financial/legal hold vs erasable profile) | Owner + counsel | Any production `purge-enabled=true` |
| PDPA controller/processor roles + commencement | Counsel (`UNVERIFIED_BY_COUNSEL` legal sources) | Consent / export / deletion product claims |
| Destructive purge of audit / membership / credentials / tokens | Owner + counsel | Expanding scheduler scope beyond operational tables |
| Processor register + breach/rights runbooks | Owner + counsel | Commercial PII processing claims |
| Restore drill after a future purge activation | Ops + owner | Release-freeze restore evidence |

## Disposition

| Item | Disposition | Notes |
| --- | --- | --- |
| Engineering fail-closed defaults + dry-run operational purge | `FIXED` (continuous) | Cite `10-…`; do not re-land |
| Field-level processing inventory | `FIXED` (docs) | Counsel-unverified lawful basis |
| Owner-approved retention schedule | `OPEN` | External |
| Counsel PDPA / rights / processor sign-off | `OPEN` | External — ADM-02 / #18 |
| Production personal-data purge enablement | `OPEN` / blocked | Keep defaults false |

## Explicit non-claims

- Closure of [#7](https://github.com/Suthankan1/voltgrid/issues/7), [#18](https://github.com/Suthankan1/voltgrid/issues/18), or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- PDPA Record of Processing Activities approval
- Enabling `purge-enabled` or expanding purge to personal-data tables
- IdP HTTPS egress / Trivy residual (Worker C / infra lane)
- Frontend journey work
