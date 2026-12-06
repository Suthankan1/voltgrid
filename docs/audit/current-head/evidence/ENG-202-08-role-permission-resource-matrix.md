# ENG-202-08 — Role–permission–resource matrix

| Field | Value |
| --- | --- |
| Task | `ENG-202-08` / #585 |
| Parent | #4 |
| Tested SHA | `474048742c973b6732c31f64175754d2a65fb94f` (signed) |
| Candidate base | `d735ffdaa0e5892a85a9c727fc23af34b009e0b1` |
| Sources of truth | `RolePermissions.java`, `Permission.java`, `Role.java` (Station); `OperationsPermission.java`, `OrganizationRole.java` (Operations) |
| Credit | ADR 0004; AUD-NEW-001; HOST-01 `SITE_HOST`; VG-202 inventories [`04-graphql-authorization-inventory.md`](../../verification/vg-202/final-acceptance/04-graphql-authorization-inventory.md), [`12-remaining-station-jwt-role-matrix.md`](../../verification/vg-202/final-acceptance/12-remaining-station-jwt-role-matrix.md) |

## Task role aliases → membership roles

| Task wording | Membership role | Notes |
| --- | --- | --- |
| OWNER | `ORG_OWNER` | Station + Operations |
| ADMIN | `ORG_ADMIN` | Station + Operations |
| OPERATOR / SUPPORT / FINANCE / TECHNICIAN | same names | Station + Operations |
| HOST | `SITE_HOST` | Station membership + site assignment; Operations denies all Ops capabilities. Operator invite UI (`admin/members/page.tsx`) currently omits `SITE_HOST` from the selectable list. |
| DRIVER | _(not an org role)_ | Subject ownership and/or `Permission.DRIVER_COMMAND` on Station; Ops `driverIntakeComplaint` / `driverComplaintStatus` bind signed-in subject + active org (bypass `OperationsPermission`) |
| FLEET | _(not an org role)_ | `FleetMemberRole` (`FLEET_ADMIN` / `FLEET_DISPATCHER` / `FLEET_VIEWER`) exists in schema; GraphQL auth uses org `ORG_READ` / `ORG_MANAGE` only — fleet-role matrix not wired |

Also present: `PLATFORM_ADMIN` (all Station permissions; elevated on every Operations permission; JWT claim, not assignable org membership).

## Station Role × Permission matrix

Locked by `RolePermissionMatrixTests` against `RolePermissions`.

| Permission | PLATFORM_ADMIN | ORG_OWNER | ORG_ADMIN | OPERATOR | TECHNICIAN | SUPPORT | FINANCE | SITE_HOST |
| --- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| `org:read` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `org:manage` | ✓ | ✓ | — | — | — | — | — | — |
| `member:read` | ✓ | ✓ | ✓ | — | — | — | — | — |
| `member:manage` | ✓ | ✓ | — | — | — | — | — | — |
| `site:read` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `site:manage` | ✓ | ✓ | ✓ | — | — | — | — | — |
| `station:read` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `station:register` | ✓ | ✓ | ✓ | — | — | — | — | — |
| `station:manage` | ✓ | ✓ | ✓ | — | ✓ | — | — | — |
| `station:command` | ✓ | ✓ | ✓ | — | ✓ | — | — | — |
| `driver:command` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | — |
| `credential:*` | ✓ | ✓ | ✓ | — | — | — | — | — |
| `token:manage` | ✓ | ✓ | ✓ | — | — | — | — | — |
| `session:read` | ✓ | ✓ | ✓ | ✓ | — | ✓ | ✓ | ✓ |
| `meter:read` | ✓ | ✓ | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `integrity:read` | ✓ | ✓ | ✓ | ✓ | ✓ | — | ✓ | — |
| `tariff:read` | ✓ | ✓ | ✓ | ✓ | — | ✓ | ✓ | ✓ |
| `tariff:manage` | ✓ | ✓ | ✓ | — | — | — | ✓ | — |
| `receipt:read` | ✓ | ✓ | ✓ | ✓ | — | ✓ | ✓ | ✓ |
| `receipt:issue` | ✓ | ✓ | ✓ | — | — | — | ✓ | — |
| `ledger:read` | ✓ | ✓ | ✓ | — | — | ✓ | ✓ | — |
| `ledger:write` | ✓ | ✓ | ✓ | — | — | — | ✓ | — |
| `refund:manage` | ✓ | ✓ | ✓ | — | — | — | ✓ | — |
| `reconcile:manage` | ✓ | ✓ | ✓ | — | — | — | ✓ | — |
| `audit:read` | ✓ | ✓ | ✓ | — | — | — | — | — |

`docs/security/identity-and-access-architecture.md` §4 is a partial historical view (missing `SITE_HOST`, command/token/tariff/receipt/ledger permissions). Prefer `RolePermissions.java` + this evidence.

## Station GraphQL → permission (resource operations)

Every Station GraphQL query/mutation under `services/station-service/.../api/graphql` calls `tenantAuthorizationService.assertAuthorized(..., Permission.*)` (or creates org with creator `ORG_OWNER`). Classification:

| Class | Meaning | Coverage |
| --- | --- | --- |
| Core org/station/session/credential fields | Fine `Permission.*` + signed JWT HTTP matrix | VG-202 `04-…inventory.md` + `StationJwtHttpAcceptanceTests` (re-run this tip) |
| Host portal | `SITE_READ` + assignment scope | `HostPortalQueryServiceTests` / host GraphQL tests |
| Driver subject paths | `DRIVER_COMMAND` and/or subject ownership | JWT matrix + driver ownership cases in `StationJwtHttpAcceptanceTests` |
| Fleet / wallet / OCPI / V2G / promotions / etc. | Coarse `ORG_READ` / `ORG_MANAGE` | Permission asserted; role×field signed JWT matrix not exhaustive (product surfaces beyond VG-202 core inventory) |
| Authorization Service gRPC | Device/token plane | Out of human org matrix (ENG-202-10) |

Representative controller groups: `StationGraphQlController`; `StationTransactionGraphQlController`; tariff/receipt/refund; `HostPortalGraphQlController`; `FleetPortalGraphQlController` / allowance / reimbursement; driver vehicle/reservation/waitlist/route.

## Operations GraphQL → permission × role

Locked by `OperationsPermissionMatrixTests`. `PLATFORM_ADMIN`, `ORG_OWNER`, and `ORG_ADMIN` pass every Operations permission. `SITE_HOST` is denied all Operations permissions (host reads stay on Station).

| Operations permission | Additional roles |
| --- | --- |
| `STATION_STATUS_READ` | OPERATOR, TECHNICIAN, SUPPORT, FINANCE |
| `TICKET_READ` / `TICKET_MANAGE` | OPERATOR, TECHNICIAN, SUPPORT |
| `COMPLAINT_SUPPORT` | OPERATOR, SUPPORT |
| `NOTIFICATION_READ` | OPERATOR, SUPPORT |
| `NOTIFICATION_MANAGE` | SUPPORT |
| `FRAUD_READ` / `FRAUD_REVIEW` | FINANCE |
| `FRAUD_RULE_MANAGE` | _(elevated only)_ |
| `MAINTENANCE_READ` | OPERATOR, TECHNICIAN |
| `MAINTENANCE_MANAGE` | TECHNICIAN |
| `SLA_READ` | OPERATOR, TECHNICIAN, SUPPORT, FINANCE |
| `SLA_MANAGE` | OPERATOR |

Field→permission mapping: each Operations GraphQL controller method calls `authorizedOrganization(..., OperationsPermission.*)`, except driver complaint fields which authorize via signed-in subject + organization (AUD-NEW-001).

## Commands

```sh
# Station matrix locks + host smoke
cd services/station-service
./mvnw -Dtest=RolePermissionMatrixTests,HostPortalQueryServiceTests test
# → 5/0/0 and 5/0/0

# Station signed JWT role matrix + tenant auth unit
./mvnw -Dtest=StationJwtHttpAcceptanceTests,TenantAuthorizationServiceTests test
# → 32/0/0 and 5/0/0

# Operations
cd services/operations-service
./mvnw -Dtest=OperationsPermissionMatrixTests,OperationsJwtHttpAcceptanceTests test
# → 4/0/0 and 36/0/0
```

Artifacts: `/opt/cursor/artifacts/eng-202-08-station-matrix.log`, `/opt/cursor/artifacts/eng-202-08-ops-matrix.log`, `/opt/cursor/artifacts/eng-202-08-station-jwt.log`

## Changes in this delivery

- `RolePermissionMatrixTests` — locks Station role×permission matrix
- `OperationsPermissionMatrixTests` — locks Operations permission×role grants/denials including `SITE_HOST`
- Evidence document (aliases, matrices, GraphQL classification, VG-202 credit)

## Limitations

- No `DRIVER` org role; `FleetMemberRole` exists but is unused by GraphQL authorization (org permissions only).
- Operator invite UI omits `SITE_HOST`; Ops org-wide resolvers intentionally deny hosts.
- Product GraphQL surfaces beyond the VG-202 core inventory are permission-gated but not exhaustively role×field JWT-tested.
- Full Station Maven suite and Keycloak membership lifecycle not re-run in this slice.
- Tracker ledger deferred (exclusive writer).
- Independent human review still required.
