# FLT-01 fleet portal GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#41](https://github.com/Suthankan1/voltgrid/issues/41) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Queries `fleetPortalStatus`, `fleets`, `fleetAssignmentHistory`, `fleetVehicleReadiness`, fail-closed `fleetFinanceView`.
2. Mutations `createFleet` and `assignFleetVehicle` (prior assignment periods closed; history immutable).
3. Finance stays DISABLED; MISSING/STALE readiness never invents SoC claims.
4. Authorization via `ORG_READ` / `ORG_MANAGE`.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=FleetPortalServiceTests,FleetPortalGraphQlControllerTests test
# BUILD SUCCESS
```

## Not claimed

- Fleet pilot UI / corporate billing agreement
- Invented readiness or reconciled cost exports
- Closure of #41 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
