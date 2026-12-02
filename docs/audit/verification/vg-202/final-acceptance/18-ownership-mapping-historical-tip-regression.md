# VG-202 — Historical ownership mapping tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#4](https://github.com/Suthankan1/voltgrid/issues/4) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #4).

Tip-refreshes landed [06-ownership-mapping-and-audit-lifecycle.md](06-ownership-mapping-and-audit-lifecycle.md) / [02-historical-migration-verification.md](02-historical-migration-verification.md). Recreates closed empty `#337` content on tip `d3c11be8` (new PR; do not reopen `#337`). Dossier **18** pairs with BFF tip **17** (recreated separately).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `d3c11be8bb934d2fa8637d1d7f035dd0f9a504ff` (`#360`+`#367`+`#369`–`#371` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Quarantine legacy ownership | Flyway `V18__quarantine_unverified_legacy_station_ownership.sql` | `HistoricalStationMigrationTests` |
| Approved `mapStation` fences | `STATION_REGISTER` + site ownership + PLATFORM_ADMIN reassign | GraphQL controller + multi-tenant tests |
| Audit trail | `STATION_MAPPED` with allowlisted metadata | `AdministrativeAuditService` + tests |
| Mac static gate | Snippet contract over map/audit/V18 | `verify-vg202-ownership-mapping-contract.py` |

## Automated evidence

```bash
python3 tests/infrastructure/verify-vg202-ownership-mapping-contract.py

cd services/station-service
./mvnw -Dtest=MultiTenantStationGraphQlTests,AdministrativeAuditServiceTests,HistoricalStationMigrationTests,StationJwtHttpAcceptanceTests test
```

## Coordination

- Avoids open peer lanes and open tip PRs.
- Does not claim production Flyway cutover or closure of #4.

## Not claimed

- Production historical cutover runbook execution beyond V18 quarantine invariants
- Closure of #4 / #64
- Commercial activation / partner enablement
