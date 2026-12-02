# DRV-03 driver vehicle GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#40](https://github.com/Suthankan1/voltgrid/issues/40) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Queries `vehicleCatalogueStatus`, `driverVehicles`, `evaluateEvseCompatibility`.
2. Mutations create / set-default / soft-delete for USER_DECLARED vehicles.
3. `catalogueMode` stays `UNVERIFIED_ONLY`; charge curve and arrival range claims stay false.
4. Missing EVSE/vehicle metadata yields `UNKNOWN` compatibility (never invents).
5. Authorization via `DRIVER_COMMAND`; ownership isolation enforced.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=DriverVehicleServiceTests,DriverVehicleGraphQlControllerTests test
# BUILD SUCCESS
```

## Not claimed

- Verified catalogue onboarding / license review
- Guaranteed charge speed or arrival range
- Closure of #40 / #64

Tip regression: [04-vehicle-profile-tip-regression.md](04-vehicle-profile-tip-regression.md).
- Partner/OCPI/payment/CommercialActivationGate enablement
