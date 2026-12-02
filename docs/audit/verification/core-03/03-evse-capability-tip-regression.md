# CORE-03 EVSE capability model — tip regression

Dated 2026-12-02 (Asia/Colombo). Product foundation residual for [#20](https://github.com/Suthankan1/voltgrid/issues/20) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #20).

Tip-refreshes [01-evse-capability-foundation.md](01-evse-capability-foundation.md) and [02-connector-capability-graphql-update.md](02-connector-capability-graphql-update.md) on current `main`: optional capability columns stay nullable (unknown ≠ invented), GraphQL `updateConnectorCapability` keeps optimistic versioning + audit, and `supported_commands_json` missing/blank continues to **fail closed** for remote commands. Commercial / live hardware gates remain **DISABLED**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `07751620` (post `#344`/`#345` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| EVSE identity + nullable ratings | Flyway `V29__evse_capability_model_foundation.sql` | `EvseCapabilityMigrationTests` |
| Unknown capability valid | `ConnectorCapabilityValidator` + `isFullyUnknown()` | `ConnectorCapabilityValidatorTests` |
| GraphQL update + optimistic version | `updateConnectorCapability` / `expectedCapabilityVersion` | Controller + `UpdateConnectorCapabilityInput` |
| Audit | `CONNECTOR_CAPABILITY_UPDATED` | `StationGraphQlController` |
| Command fail-closed | `ConnectorCommandCapabilityGate` — null/blank JSON never enables | `ConnectorCommandCapabilityGateTests` |
| Live / commercial gates | Stay DISABLED — no `CommercialActivationGate` enablement | Explicit non-claim |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=ConnectorCapabilityValidatorTests,EvseCapabilityMigrationTests,ConnectorCommandCapabilityGateTests,StationConnectorStatusServiceTests,StationGraphQlControllerTests test

python3 tests/infrastructure/verify-core03-evse-capability-contract.py
```

## Coordination

- Avoids `#308` OPS-01 UI, `#315`/`#316`/`#319`/`#321`–`#322`/`#324`/`#326`/`#329`/`#334`–`#337`.
- Avoids Worker A late-Accepted / timeout matrix and Worker B CORE-02 geospatial.

## Not claimed

- Closure of [#20](https://github.com/Suthankan1/voltgrid/issues/20) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Operator UI capability editor
- Verified hardware / simulator reconciliation inventing ratings
- Enablement of live remote commands or `CommercialActivationGate`
