# INT-01 OCPI readiness foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#45](https://github.com/Suthankan1/voltgrid/issues/45).

## Scope

1. Flyway `V51__ocpi_readiness_foundation.sql` — sandbox credentials/version negotiation; live modules empty; live_sync_authorized=false.
2. `OcpiReadinessService` — CPO/eMSP sandbox handshake toward OCPI 2.3 with optional 2.2.1 compatibility flag.
3. `OcpiActivationMode.DISABLED` — no live partner module sync.
4. Operator-web `ocpi-policy` mirrors the gate.

Partner API live traffic, payments, and `CommercialActivationGate` stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=OcpiReadinessServiceTests,OcpiMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/ocpi-policy.test.mjs
# pass
```

## Not claimed

- Partner conformance
- Live Locations/Tariffs/Tokens/Sessions/CDRs/Commands sync
- Closure of #45
