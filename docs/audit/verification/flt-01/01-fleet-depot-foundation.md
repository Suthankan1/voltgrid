# FLT-01 fleet/depot portal foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#41](https://github.com/Suthankan1/voltgrid/issues/41).

## Scope

1. Flyway `V37__fleet_depot_foundation.sql` — fleets, depots, memberships, vehicle assignments with effective periods.
2. `FleetPortalService` — cross-fleet/org isolation; reassignment closes prior periods (history immutable).
3. Readiness requires telemetry (`MISSING`/`STALE` never invent SoC).
4. `FleetFinanceViewMode.DISABLED` — corporate billing/cost views gated.
5. Operator-web `fleet-portal-policy` mirrors gates.

Partner APIs, OCPI, payments, and `CommercialActivationGate` remain disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=FleetPortalServiceTests,FleetDepotMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/fleet-portal-policy.test.mjs
# pass
```

## Not claimed

- Fleet pilot UI / corporate billing agreement
- Invented readiness or reconciled cost exports
- Closure of #41
