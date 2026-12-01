# OPS-01 capability-gated remote commands foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#23](https://github.com/Suthankan1/voltgrid/issues/23).

## Scope

1. `ConnectorCommandCapabilityGate` — unknown/blank/malformed `supported_commands_json` never enables commands; EVSE-scoped for start.
2. `RemoteStationCommandService` wraps durable `StationCommandService` for product path only (OCPP/simulator keep direct access).
3. GraphQL `requestStartTransaction` / `requestStopTransaction` with `STATION_COMMAND` permission and administrative audit.
4. Roles: ORG_OWNER, ORG_ADMIN, TECHNICIAN (and PLATFORM_ADMIN) receive `STATION_COMMAND`.

Commercial activation stays counsel-gated; this slice does not wire `CommercialActivationGate`. No live-hardware claims; fixtures must set explicit allow-lists.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=ConnectorCommandCapabilityGateTests,StationGraphQlControllerTests,MultiTenantStationGraphQlTests test
# BUILD SUCCESS
```

## Not claimed

- Unlock/reset/ChangeAvailability/firmware
- Closure of #23

Operator UI remote command controls: see [02-operator-remote-command-ui.md](02-operator-remote-command-ui.md).
