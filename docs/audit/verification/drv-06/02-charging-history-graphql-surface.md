# DRV-06 charging history GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#33](https://github.com/Suthankan1/voltgrid/issues/33) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. JPA mapping for `driver_session_ownership` plus `DriverChargingHistoryCatalogService` join to transactions/receipts.
2. Station GraphQL `driverChargingHistory` — ownership subject from `SecurityContext`; foreign sessions omitted.
3. `exportMode` always `DISABLED`; missing receipts stay missing (no invented totals).
4. Driver-web `interpretDriverHistoryPage` refuses suspicious ENABLED export / paid-invoice claims.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=DriverChargingHistoryQueryServiceTests,DriverChargingHistoryCatalogServiceTests,StationTransactionGraphQlControllerTests,StationTransactionGlobalQueryTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/driver-history-policy.test.mjs
# pass
```

## Not claimed

- Privacy-approved export enablement
- Privacy-approved export enablement (PWA `/history` chrome: see [04-driver-history-page-chrome.md](04-driver-history-page-chrome.md))
- Closure of #33 / #64
- Any live payment / partner / OCPI / CommercialActivationGate enablement
