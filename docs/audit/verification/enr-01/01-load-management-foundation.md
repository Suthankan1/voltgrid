# ENR-01 load management foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#57](https://github.com/Suthankan1/voltgrid/issues/57).

## Scope

1. Flyway `V43__site_load_management_foundation.sql` — site import limits + static EVSE allocations.
2. `LoadManagementService` — publish limit, static allocate with aggregate cap, remaining amps.
3. `DynamicLoadControlMode.DISABLED` — no live remote SetChargingProfile; local safety overrides.
4. Operator-web `load-management-policy` mirrors the gate.

Partner/OCPI/payments/`CommercialActivationGate`/`PublicUptimeClaimMode` stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=LoadManagementServiceTests,LoadManagementMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/load-management-policy.test.mjs
# pass
```

## Not claimed

- Live dynamic load control on hardware
- Electrical partner sign-off
- Closure of #57
