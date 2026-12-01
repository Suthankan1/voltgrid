# DRV-06 charging history foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#33](https://github.com/Suthankan1/voltgrid/issues/33).

## Scope

1. Flyway `V33__driver_session_ownership_foundation.sql` — immutable auth-time ownership; unique per org/station/transaction; append/read privileges only.
2. `DriverChargingHistoryQueryService` — driver-scoped pagination, foreign-session denial, truthful missing receipts, export DISABLED.
3. Driver-web `driver-history-policy` — export/paid-invoice claims stay off.

Map tiles, licensed payments, and `LiveHardwareDispatchMode` remain disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=DriverChargingHistoryQueryServiceTests,DriverSessionOwnershipMigrationTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/driver-history-policy.test.mjs
# pass
```

## Not claimed

- GraphQL driver history API / OIDC driver role wiring
- Privacy-approved export
- Closure of #33
