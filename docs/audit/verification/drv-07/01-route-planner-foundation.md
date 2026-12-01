# DRV-07 route planner foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#55](https://github.com/Suthankan1/voltgrid/issues/55).

## Scope

1. Flyway `V44__route_planner_foundation.sql` — route plan requests + stops.
2. `RoutePlannerService` — consent/compatibility/coverage/freshness gates; synthetic plan only.
3. `LicensedRoutingProviderMode.DISABLED` — no live routing provider; no SoC/availability guarantees.
4. Driver-web `route-planner-policy` mirrors the gate.

Partner/OCPI/payments/`CommercialActivationGate`/`DynamicLoadControlMode` stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=RoutePlannerServiceTests,RoutePlannerMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/route-planner-policy.test.mjs
# pass
```

## Not claimed

- Licensed map/routing provider integration
- Guaranteed arrival SoC or charger availability
- Closure of #55
