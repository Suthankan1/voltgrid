# DRV-06 charging history — page-bounds tip regression

Dated 2026-12-02 (Asia/Colombo). Product foundation residual for [#33](https://github.com/Suthankan1/voltgrid/issues/33) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #33).

Tip-refreshes [01-charging-history-foundation.md](01-charging-history-foundation.md) and [02-charging-history-graphql-surface.md](02-charging-history-graphql-surface.md) on current `main`, with emphasis on **beyond-page-bounds rejection** after VG-205/`#315`: `DriverChargingHistoryQueryService` and GraphQL `driverChargingHistory` call `PageBounds.requirePageSize` (no silent clamp), ownership-scoped pages stay fail-closed for foreign sessions / missing receipts, and `DriverHistoryExportMode.DISABLED` continues to block export / paid-invoice claims. Map tiles, licensed payments, and `LiveHardwareDispatchMode` remain **DISABLED**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332` (post `#316` on `main`; includes `#315` page-bounds) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Ownership foundation | Flyway `V33__driver_session_ownership_foundation.sql` | Immutable auth-time ownership |
| Page bounds | `PageBounds.requirePageSize` in query + GraphQL (reject oversized; no `Math.min` clamp) | `DriverChargingHistoryQueryService` / `StationTransactionGraphQlController` |
| History query | Driver-scoped pagination; foreign denial; missing receipts truthful | `DriverChargingHistoryQueryServiceTests` |
| GraphQL surface | `driverChargingHistory` + `exportMode=DISABLED` | Schema + controller |
| Driver policy | `interpretDriverHistoryPage` refuses ENABLED export / paid-invoice claims | `driver-history-policy.test.mjs` |
| Live / commercial gates | Stay DISABLED — no export, payments, live hardware, OCPI | Explicit non-claim |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=DriverChargingHistoryQueryServiceTests,DriverChargingHistoryCatalogServiceTests,DriverSessionOwnershipMigrationTests,StationTransactionGraphQlControllerTests test

cd ../../apps/driver-web
node --test tests/driver-history-policy.test.mjs

python3 tests/infrastructure/verify-drv06-charging-history-contract.py
python3 tests/infrastructure/verify-vg205-page-bounds-contract.py
```

## Coordination

- Avoids Worker A DRV-04 (`#353`) and Worker B PAY-02 (`#354`).
- Avoids open INT-03 (`#355`), FLT-01/02 (`#351`/`#352`), and peer tip PRs.

## Not claimed

- Closure of [#33](https://github.com/Suthankan1/voltgrid/issues/33) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Privacy-approved export enablement
- Driver PWA history page chrome
- Live payment / partner / OCPI / `CommercialActivationGate` enablement
