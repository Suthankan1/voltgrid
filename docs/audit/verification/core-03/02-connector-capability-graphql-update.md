# CORE-03 connector capability GraphQL update

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#20](https://github.com/Suthankan1/voltgrid/issues/20) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Mutation `updateConnectorCapability(input)` — validates via `ConnectorCapabilityValidator`.
2. Null ratings/standards remain unknown; fully unknown clears capability source/verifiedAt.
3. Optimistic concurrency with `expectedCapabilityVersion`.
4. Authorization via `STATION_MANAGE`; audited as `CONNECTOR_CAPABILITY_UPDATED`.
5. Does not invent supported commands or enable live hardware / CommercialActivationGate.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=ConnectorCapabilityValidatorTests,MultiTenantStationGraphQlTests,StationGraphQlControllerTests test
# BUILD SUCCESS
```

## Not claimed

- Operator UI capability editor
- Hardware verification / simulator reconciliation
- Closure of #20 / #64
