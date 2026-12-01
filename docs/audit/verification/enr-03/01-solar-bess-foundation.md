# ENR-03 solar / BESS foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#62](https://github.com/Suthankan1/voltgrid/issues/62).

## Scope

1. Flyway `V48__solar_bess_foundation.sql` — meter/PV/BESS snapshots and shadow optimization plans with `live_dispatch_authorized=false` constraint.
2. `SolarBessService` — verified telemetry ingest, safe fallback on missing/stale/outage, battery/inverter/grid-cap checks, conflicting schedule supersede.
3. `SolarBessDispatchMode.DISABLED` — no live inverter setpoint; partner integration unauthorized.
4. Operator-web `solar-bess-policy` mirrors the gate.

Partner/OCPI/payments/`CommercialActivationGate` and other gated modes stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=SolarBessServiceTests,SolarBessMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/solar-bess-policy.test.mjs
# pass
```

## Not claimed

- Live inverter / storage partner control
- Closure of #62
