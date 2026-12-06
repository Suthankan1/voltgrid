# ENG-202-01 — Human identity entry points and trust boundaries

**Task:** ENG-202-01 / [#578](https://github.com/Suthankan1/voltgrid/issues/578)
**Observation UTC:** 2026-12-06T06:20:00Z
**Audited main:** `eef16ef74ce6ae3ce4113860c4e40a3ade143962`
**Classification:** VERIFY → ALREADY_VERIFIED (inventory; no production code change)

## Acceptance

Inventory BFF routes, OIDC callbacks, backend HTTP/GraphQL and gRPC identities; identify trust boundaries.

## Trust model

Browser holds opaque session cookie only → BFF holds OIDC tokens server-side (ADR 0018) → backends validate Bearer JWT (iss/aud/exp/typ/sub) and derive tenant/role from Station membership. `X-Tenant-Id` is a session-derived hint; membership is re-checked. Never trust browser-supplied tenant/role as authority.

## Inventory (summary)

| Entry point | Protocol | Actor/tenant derivation | Trust boundary | Evidence / tests | Gaps → later tasks |
| --- | --- | --- | --- | --- | --- |
| Operator OIDC login/callback/session/logout/switch-org | HTTP BFF | `verifiedSession` + Station membership; PKCE/state/nonce | Browser↔BFF opaque cookie; BFF↔IdP | oidc-provider/startup tests; postgres-runtime; #1121/#1125 | ENG-202-03 redirect/CSRF depth |
| Driver OIDC login/callback/session/logout | HTTP BFF | Same; cookies `voltgrid_driver_*`; no switch-org | Separate cookie namespace | Driver auth + postgres-runtime; AUD-NEW-002 | — |
| Shared Postgres session store | Postgres RPC + AES-GCM | Handle hash → grant + encrypted tokens | App DB roles; fail-closed prod | `test-postgres-store.py`, `test-postgres-runtime.mjs`; ADR 0018 | Prod topology #520 / ENG-202-14 |
| BFF `getAuthHeaders` / mutation Origin check | Server-only | Cookie → Bearer + `X-Tenant-Id` | No browser bearer; Driver no env fallback | aud-new-002 fail-closed; X-FE-003 | — |
| Station JWT filter + `JwtTokenValidator` | HTTP Bearer | JWT claims + membership/`X-Tenant-Id` | Resource server JWKS RS256 | `JwtTokenValidatorTests`, `StationJwtHttpAcceptanceTests` | Full negatives → ENG-202-02 |
| Station `TenantAuthorizationService` / org-access | HTTP | DB membership ACTIVE or PLATFORM_ADMIN | Authoritative tenant/role for BFFs | TenantAuthorization + DualContext tests | Matrix → ENG-202-08 |
| Operations JWT filter + Station org-access | HTTP Bearer | JWT + live Station role | Fail-closed if Station denies | `OperationsJwtHttpAcceptanceTests` (36) | ENG-202-02/07 |
| Operations GraphQL permission guards | GraphQL | `authorizedOrganization` / session userId | AUD-NEW-001 | Batch 003 evidence | Matrix ENG-202-08/09 |
| Authorization gRPC service keys | gRPC | Service identity only | Not human OIDC | Service auth tests | Out of human scope → ENG-202-10 device |
| OCPP device credentials | WebSocket | Device identity | Device plane | OCPP auth ITs | ENG-202-10 |

## Canonical paths

- BFF: `apps/operator-web/src/app/api/auth/*/route.ts`, `apps/driver-web/src/app/api/auth/*/route.ts`, `apps/*/src/lib/{auth,oidc}.ts`, `apps/shared-auth/{browser-session,postgres-session}.ts`
- SQL: `infrastructure/postgresql/browser-sessions/001-*.sql`, `002-*.sql`
- Station: `.../api/security/{JwtTokenValidator,OperatorApiSecurityFilter,OrganizationAccessController}.java`, `TenantAuthorizationService.java`
- Operations: `.../api/security/{JwtTokenValidator,OperatorApiSecurityFilter}.java`
- ADRs: `docs/adr/0001-human-identity-and-external-oidc-provider.md`, `docs/adr/0018-multi-replica-browser-sessions.md`

## Prior credit (applicability checked on this main)

#1121 Postgres BFF sessions; #1124/#1125 / X-FE-003/004; Batch 003 AUD-NEW-001/002; ADR 0018. Historical `F-SEC-*` OPEN labels in older audit prose are stale relative to merged tracker ALREADY_VERIFIED rows.

## Limitations

- Inventory only; does not close ENG-202-02..10 criteria.
- Production shared-BFF topology/restore (#520) remains an external gate.
- Shared TASKS/CHECKPOINT deferred; exclusive writer free after Batch 006 open PRs merge — record here for post-merge ledger.
