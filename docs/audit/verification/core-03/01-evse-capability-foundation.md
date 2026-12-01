# CORE-03 EVSE capability foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#20](https://github.com/Suthankan1/voltgrid/issues/20).

## Scope

1. Flyway `V29__evse_capability_model_foundation.sql` — `station_evses` identity table; connector capability columns nullable; FK connectors → EVSEs; positive rating checks; runtime grants.
2. `ConnectorCapabilityValidator` rejects non-positive ratings and blank standards; fully unknown remains valid.
3. Domain/JPA/GraphQL expose optional capability fields; status updates preserve existing capability without inventing values.
4. Writer ensures EVSE row exists before connector upsert.

Commercial activation stays counsel-gated; this slice does not wire `CommercialActivationGate`. See `docs/compliance/external-counsel-gates.md`.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=ConnectorCapabilityValidatorTests,EvseCapabilityMigrationTests,StationConnectorStatusServiceTests test
# BUILD SUCCESS
```

## Not claimed

- Verified hardware evidence, simulator capability reconciliation, or command gating from supported_commands_json
- Operator UI for editing EVSE/connector capability
- Closure of #20
