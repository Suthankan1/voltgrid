# VG-205 page limits / indexes / optimistic lock — tip regression + DRV list parity

Dated 2026-12-02 (Asia/Colombo). Refs [#7](https://github.com/Suthankan1/voltgrid/issues/7) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #7).

Original cell [#189](https://github.com/Suthankan1/voltgrid/pull/189) / [09-…](09-page-limits-indexes-optimistic-lock.md). After GraphQL product drain, DRV-02 `discoverSites` and DRV-06 `driverChargingHistory` still **silently clamped** oversized pages. This residual restores VG-205 reject semantics (`InvalidPageSizeException` → GraphQL `INVALID_PAGE_SIZE`) and re-runs tip regression for indexes/`@Version`.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `3f9570e0f6bdde2664a80105ca375682bee35893` (`#311` on `main`) |

## Change

| Item | Delivery |
| --- | --- |
| `StationDiscoveryQueryService` | Reject explicit size outside `PageBounds` (no silent clamp) |
| `DriverChargingHistoryQueryService` | Same reject contract before empty/filter paths |
| GraphQL controllers | `discoverSites` / `driverChargingHistory` call `PageBounds.requirePage` / `requirePageSize` |
| Tip regression | V58 indexes + membership `@Version` + core bounded GraphQL suite still green |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=StationDiscoveryQueryServiceTests,DriverChargingHistoryQueryServiceTests,GraphQlBoundedDataAccessIntegrationTests,OrganizationMembershipOptimisticLockIntegrationTests,Vg205ListIndexAndRowVersionMigrationTests test

python3 tests/infrastructure/verify-vg205-page-bounds-contract.py
```

## Not claimed

- Owner/counsel purge enablement (`11-…`)
- Closure of #7 / #64
- OPS-01 operator UI (`#308`) / DRV-01 shell UI (`#311` already merged; no UI changes here)
