# DRV-09 waitlist/queue ETA foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#56](https://github.com/Suthankan1/voltgrid/issues/56).

## Scope

1. Flyway `V45__waitlist_queue_foundation.sql` — opt-in waitlist distinct from reservations.
2. `WaitlistService` — join/cancel/expire/no-show; duplicate prevention; ETA with min sample threshold.
3. `GuaranteedStartTimeMode.DISABLED` — ETA always labeled uncertain; no guaranteed start.
4. Driver-web `waitlist-policy` mirrors the gate.

Partner/OCPI/payments/`CommercialActivationGate` stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=WaitlistServiceTests,WaitlistMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/waitlist-policy.test.mjs
# pass
```

## Not claimed

- Notification dispatch UI
- Closure of #56
