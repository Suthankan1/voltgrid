# AUTH-01 operator token GraphQL / UI surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#22](https://github.com/Suthankan1/voltgrid/issues/22) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Authorization Service `ListTokens` gRPC + `AuthorizationTokenLifecycleService.listByOrganization` (tenant inventory; rejects legacy quarantine org sentinel).
2. Station `AuthorizationClient` lifecycle APIs (`issueToken` / `assignToken` / `revokeToken` / `listTokens`) via `GrpcAuthorizationClient`; authorize-only clients keep default unsupported lifecycle methods.
3. Station GraphQL query/mutations gated by `Permission.TOKEN_MANAGE` (ORG_OWNER / ORG_ADMIN); administrative audit on issue/assign/revoke.
4. Operator Web `/admin/tokens` — issue / assign / revoke; UI retains suffixes only (raw RFID forwarded once, never listed).

Commercial activation stays counsel-gated; this slice does **not** enable `CommercialActivationGate`. No hardware / live RFID acceptance claimed.

## Evidence

```bash
cd services/authorization-service
./mvnw -Dtest=AuthorizationTokenLifecycleServiceTests test
# BUILD SUCCESS (includes listByOrganization)

cd services/station-service
./mvnw -Dtest=GrpcAuthorizationClientTests,MultiTenantStationGraphQlTests test
# BUILD SUCCESS
```

Operator Web route wiring: `ADMIN_NAV` entry + `admin-api` GraphQL client helpers for authorization token inventory/mutations.

## Not claimed

- Physical RFID reader / live charger authorize path acceptance
- Offline local-list sync / SendLocalList
- Closure of #22 / #64
- Any live payment / partner / OCPI / CommercialActivationGate enablement
