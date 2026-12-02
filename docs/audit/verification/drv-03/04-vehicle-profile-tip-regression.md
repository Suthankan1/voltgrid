# DRV-03 — vehicle profile tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#40](https://github.com/Suthankan1/voltgrid/issues/40) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #40).

Original cells [01-…](01-vehicle-profile-foundation.md), [02-…](02-jpa-driver-vehicle-store.md), [03-…](03-vehicle-graphql-surface.md). Re-verifies USER_DECLARED vehicle CRUD/compatibility and **gates kept closed** (`VehicleCatalogueMode.UNVERIFIED_ONLY`; verified catalogue promotion off; charge curve / arrival range claims always false). Missing metadata stays `UNKNOWN` (never invents).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `926aea895ff796a624aa873eb6ce68c070866be5` (`#378` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema vehicles/catalogue | Flyway `V36__driver_vehicle_profile_foundation.sql` | Migration tests |
| Catalogue UNVERIFIED_ONLY | `DriverVehicleService.CATALOGUE_MODE` | Unit + GraphQL |
| No performance claims | Status/compatibility hard-code false | GraphQL asserts |
| UNKNOWN on missing metadata | `EvseCompatibilityService` | GraphQL evaluate test |
| Driver policy mirror | `vehicle-compatibility-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-drv-03-vehicle-profile-contract.py

cd services/station-service
./mvnw -Dtest=DriverVehicleServiceTests,DriverVehicleProfileMigrationTests,DriverVehicleGraphQlControllerTests,JpaDriverVehicleStoreIntegrationTests test

cd apps/driver-web
node --test tests/vehicle-compatibility-policy.test.mjs
```

## Coordination

- Avoids open PRs including AUTH-02 (`#386`) and peer inventory lanes; skips PAY-07 / INT-04 / ENR-03 / MIC-01.

## Explicit non-claims

- Verified catalogue onboarding / license review
- Guaranteed charge speed or arrival range
- Closure of #40 / #64
