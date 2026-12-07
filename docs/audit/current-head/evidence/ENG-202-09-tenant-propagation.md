# ENG-202-09 — Tenant identity propagation

| Field | Value |
| --- | --- |
| Task | `ENG-202-09` / #586 |
| Parent | #4 |
| Tested SHA | this PR tip (base `7809cff0fe9413446d93f0ca8fcad63af152d75c`) |
| Credit | ADR 0003; VG-202 `03-tenancy-and-data-isolation.md`; ENG-202-01/07/08; AUD-NEW-002 |

## Propagation map (authenticated principal → export)

| Stage | Mechanism | Source |
| --- | --- | --- |
| 1. Principal | OIDC access token `sub` (+ email); opaque browser cookie only at BFF | Operator/Driver `auth.ts`; Station/Ops `JwtTokenValidator` |
| 2. Session tenant | Sign-in calls Station `GET /api/operator/organization-access`; session stores `activeOrganizationId` from membership response (not browser-supplied) | `apps/*/src/lib/auth.ts` |
| 3. BFF outbound | `Authorization: Bearer <access>` + `X-Tenant-Id: <activeOrganizationId>` from session after `organizationAccess` / `authorizeMutation` re-check | `authorizeMutation` / `getAuthHeaders` |
| 4. Filter / JWT | Bearer validated (iss/aud/exp/typ); active org = `X-Tenant-Id` if present else JWT `org_id`/`tenant_id` → `AuthenticatedUser.activeOrganizationId` | Station/Ops `OperatorApiSecurityFilter`, `JwtTokenValidator` |
| 5. Live membership | Station: DB `organization_memberships` via `TenantAuthorizationService.authorizedRole(org)` before each permission. Ops: re-calls Station organization-access for `activeOrganizationId` and fails closed on mismatch/unavailable | `TenantAuthorizationService`; Ops `OperatorApiSecurityFilter.organizationRole` |
| 6. Resolver | GraphQL fields pass requested `organizationId` (or resource-derived org) through `assertAuthorized` / `resolveAuthorizedOrganizationId` / Ops `authorizedOrganization` (Ops also requires arg == session active org) | e.g. `StationGraphQlController`, `SettlementExportGraphQlController`, Ops controllers |
| 7. Service / repository | Queries and writes scoped by authorized `organizationId` (stations, memberships, audits, projections) | JPA repos; Ops `station_status_projections.organization_id` |
| 8. Event / outbox / Kafka | Station status events carry station `organizationId` in outbox payload; Ops projection rejects event org ≠ projection org (DLT, no receipt) | `StationStatusChangedEvent` / outbox writer; `ProjectingStationStatusChangedHandler`; `StationStatusTenantReceiptIntegrityE2EIntegrationTests` |
| 9. Authorization gRPC | Device/token plane: station-supplied `organization_id` on authorize/lifecycle; foreign org → `FOREIGN_ORGANIZATION` (not a human BFF session hop) | `AuthorizationTokenLifecycleService`; `AuthorizationTokenLifecycleServiceTests` |
| 10. Export | GraphQL authz then `requireOwnedSnapshot`; foreign org → `Snapshot not in organization` | `SettlementExportGraphQlController`; `SettlementExportService.requireOwnedSnapshot` |

Invariant: browser/`X-Tenant-Id` is a hint only. Authority is verified JWT subject + ACTIVE membership (and permission) for the target organization. Cross-tenant GraphQL returns denial/empty/null per field contract.

## Acceptance mapping

| Criterion | Evidence |
| --- | --- |
| Trace principal → resolver → service → repository → event → export | Propagation map above against live sources on tested SHA |
| Verify before changing code | No production changes; existing cross-tenant suites re-run |
| Record SHA / commands / counts / limitations | This document |

## Commands (this tip)

```sh
cd services/station-service
./mvnw -Dtest=TenantAuthorizationServiceTests,MultiTenantStationGraphQlTests,DualContextMembershipRevocationIntegrationTests,StationJwtHttpAcceptanceTests,SettlementExportServiceTests test
# → 5 + 9 + 2 + 32 + 2 = 50 pass / 0 fail / 0 skip

cd services/operations-service
./mvnw -Dtest=OperationsJwtHttpAcceptanceTests,StationStatusDeniedAuditTests,StationStatusTenantReceiptIntegrityE2EIntegrationTests test
# → 36 + 1 + (tenant receipt E2E) — see artifact

cd services/authorization-service
./mvnw -Dtest=AuthorizationTokenLifecycleServiceTests test
# → FOREIGN_ORGANIZATION cases included
```

Artifact: `/opt/cursor/artifacts/eng-202-09-tenant-counts.txt`

## Changes in this delivery

- Evidence document (VERIFY propagation map)
- `SettlementExportServiceTests` — assert foreign-org close/export messages (`Snapshot not in organization`)

## Limitations

- Single end-to-end test spanning authenticated write → outbox JSON → Ops projection is composed of separate suites (JWT + tenant receipt E2E), not one process.
- Tracker ledger deferred (exclusive writer).
- Independent human review still required.
