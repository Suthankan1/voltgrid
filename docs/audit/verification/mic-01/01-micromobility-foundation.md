# MIC-01 micromobility foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#59](https://github.com/Suthankan1/voltgrid/issues/59).

## Scope

1. Flyway `V47__micromobility_capability_foundation.sql` — two/three-wheeler profiles + EVSE capabilities.
2. `MicromobilityService` — register profile/capability; deterministic compatibility; swap gated.
3. `BatterySwapMode.DISABLED` — no swapping claim without authorized hardware.
4. Driver-web `micromobility-policy` mirrors the gate.

Partner/OCPI/payments/`CommercialActivationGate` stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=MicromobilityServiceTests,MicromobilityMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/micromobility-policy.test.mjs
# pass
```

## Not claimed

- Battery swap operations
- Closure of #59
