# ENR-02 smart charging foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#58](https://github.com/Suthankan1/voltgrid/issues/58).

## Scope

1. Flyway `V46__smart_charging_schedule_foundation.sql` — schedules with readiness_guaranteed=false constraint.
2. `SmartChargingService` — feasibility planning, safe override within site limit.
3. `SmartChargingDispatchMode.DISABLED` — no live profile dispatch; readiness never guaranteed.
4. Operator-web `smart-charging-policy` mirrors the gate.

Partner/OCPI/payments/`CommercialActivationGate`/`GuaranteedStartTimeMode` stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=SmartChargingServiceTests,SmartChargingMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/smart-charging-policy.test.mjs
# pass
```

## Not claimed

- Live SetChargingProfile on hardware
- Closure of #58
