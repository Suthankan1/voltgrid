# ENR-04 demand response / V2G foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#63](https://github.com/Suthankan1/voltgrid/issues/63).

## Scope

1. Flyway `V49__v2g_demand_response_foundation.sql` — enrollments with `grid_export_authorized=false` constraint.
2. `V2gService` — opt-in, compatibility, protocol, and export-limit checks; supersedes conflicting enrollments.
3. `V2gActivationMode.DISABLED` — no grid export or live bidirectional dispatch.
4. Operator-web `v2g-policy` mirrors the gate.

Partner/OCPI/payments/`CommercialActivationGate` and other gated modes stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=V2gServiceTests,V2gMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/v2g-policy.test.mjs
# pass
```

## Not claimed

- Utility program activation
- Bidirectional hardware control
- Closure of #63
