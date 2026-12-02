# AUTH-01 RFID/token management — tip regression

Dated 2026-12-02 (Asia/Colombo). Product foundation residual for [#22](https://github.com/Suthankan1/voltgrid/issues/22) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #22).

Tip-refreshes [01-rfid-token-lifecycle-foundation.md](01-rfid-token-lifecycle-foundation.md) and [02-operator-token-graphql-surface.md](02-operator-token-graphql-surface.md) on current `main`: tenant issue/assign/revoke remains fingerprint-only, Station GraphQL stays `TOKEN_MANAGE`-gated, and operator `/admin/tokens` still lists suffixes only. Commercial / live hardware / offline charger modes remain **DISABLED**. No physical RFID reader path claimed.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `d3c11be8` (post `#344`/`#345` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Tenant lifecycle migration | Flyway `V3__authorization_token_tenant_lifecycle.sql` | Migration + lifecycle tests |
| Fingerprint-only persistence | `AuthorizationTokenLifecycleService` + `TokenFingerprintService` | Issue rejects duplicate fingerprint; no raw RFID store |
| gRPC lifecycle | `IssueToken` / `AssignToken` / `RevokeToken` / list | `GrpcAuthorizationService` |
| Station GraphQL surface | `issueAuthorizationToken` / `revokeAuthorizationToken` + `TOKEN_MANAGE` | `StationGraphQlController` + schema |
| Operator UI inventory | `/admin/tokens` shows `tokenSuffix` only | `apps/operator-web/.../admin/tokens/page.tsx` |
| Live / commercial gates | Stay DISABLED — no `CommercialActivationGate` / hardware accept | Explicit non-claim |

## Automated evidence

```bash
cd services/authorization-service
./mvnw -Dtest=AuthorizationTokenLifecycleServiceTests,AuthorizationTokenTenantLifecycleMigrationTests,AuthorizationDecisionServiceTests,GrpcAuthorizationServiceTests test

cd ../station-service
./mvnw -Dtest=GrpcAuthorizationClientTests,MultiTenantStationGraphQlTests test

python3 tests/infrastructure/verify-auth01-rfid-token-contract.py
```

## Coordination

- Avoids open peer lanes (`#308`/`#315`/`#316`/`#319`/`#321`–`#322`/`#324`/`#326`/`#334`–`#340`) and Worker A/B reserved slices (late-Accepted, CORE-02/04, etc.).

## Not claimed

- Closure of [#22](https://github.com/Suthankan1/voltgrid/issues/22) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Physical RFID reader / live charger authorize acceptance
- Offline local-list sync / SendLocalList / OPS-05 charger offline mode
- Enablement of `CommercialActivationGate`
