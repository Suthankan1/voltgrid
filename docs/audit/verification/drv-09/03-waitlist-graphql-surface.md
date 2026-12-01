# DRV-09 waitlist GraphQL surface

Dated 2026-12-01 (Asia/Colombo). GraphQL product surface for [#56](https://github.com/Suthankan1/voltgrid/issues/56).

## Scope

1. Queries: `waitlistStatus`, `stationWaitlist`, `waitlistEntry` (ownership-scoped).
2. Mutations: `joinWaitlist`, `cancelWaitlistEntry`.
3. `GuaranteedStartTimeMode.DISABLED` — `guaranteedStartClaimed` always false; `etaUncertain` always true.
4. Distinct from DRV-08 reservations; SESSION_READ / DRIVER_COMMAND.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=WaitlistGraphQlControllerTests test
```

## Not claimed

- Guaranteed start times
- Closure of #56
