# DRV-03 vehicle profile/compatibility foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#40](https://github.com/Suthankan1/voltgrid/issues/40).

## Scope

1. Flyway `V36__driver_vehicle_profile_foundation.sql` — driver vehicles + governed catalogue entries.
2. `DriverVehicleService` — user-declared CRUD/default/soft-delete with ownership isolation.
3. `EvseCompatibilityService` — compatible/incompatible/unknown; missing metadata is UNKNOWN.
4. `VehicleCatalogueMode.UNVERIFIED_ONLY` — verified catalogue promotion gated.
5. Driver-web `vehicle-compatibility-policy` mirrors gates (no charge curve/range claims).

Partner APIs, OCPI, payments, and `CommercialActivationGate` remain disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=DriverVehicleServiceTests,DriverVehicleProfileMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/vehicle-compatibility-policy.test.mjs
# pass
```

## Not claimed

- Verified catalogue onboarding / license review
- Guaranteed charge speed or arrival range
- Closure of #40
