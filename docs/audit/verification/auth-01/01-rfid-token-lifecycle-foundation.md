# AUTH-01 RFID/token lifecycle foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#22](https://github.com/Suthankan1/voltgrid/issues/22).

## Scope

1. Flyway `V3__authorization_token_tenant_lifecycle.sql` — `organization_id`, optional user/vehicle bindings, masked `token_suffix`, revoke timestamp, append-oriented audit table.
2. `AuthorizationTokenLifecycleService` — issue/assign/revoke; fingerprints only; rejects duplicate issue and foreign-org mutation.
3. `AuthorizationDecisionService` — optional `organization_id` on authorize; foreign/unscoped-legacy under tenant check → `FOREIGN_ORGANIZATION` (gRPC `STATION_NOT_ALLOWED`).
4. gRPC `IssueToken` / `AssignToken` / `RevokeToken`; `AuthorizeRequest.organization_id`.

Commercial activation stays counsel-gated; this slice does not wire `CommercialActivationGate`. Offline local-list sync deferred.

## Evidence

```bash
cd services/authorization-service
./mvnw -Dtest=AuthorizationTokenLifecycleServiceTests,AuthorizationTokenTenantLifecycleMigrationTests,AuthorizationDecisionServiceTests,GrpcAuthorizationServiceTests test
# BUILD SUCCESS
```

## Not claimed

- Operator UI / GraphQL product surface
- Station OCPP path always supplying organization_id (compat path remains when unset)
- Offline authorization policy / SendLocalList
- Closure of #22
