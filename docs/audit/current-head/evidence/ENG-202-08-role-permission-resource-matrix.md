# ENG-202-08 — Role–permission–resource matrix

| Field | Value |
| --- | --- |
| Task | `ENG-202-08` / #585 |
| Parent | #4 |
| Tested SHA | `474048742c973b6732c31f64175754d2a65fb94f` (signed) |
| Candidate base | `d735ffdaa0e5892a85a9c727fc23af34b009e0b1` |
| Sources of truth | `RolePermissions.java`, `Permission.java`, `Role.java` (Station); `OperationsPermission.java`, `OrganizationRole.java` (Operations) |
| Credit | ADR 0004; AUD-NEW-001 Operations GraphQL permissions; HOST-01 `SITE_HOST` |

## Task role aliases → membership roles

| Task wording | Membership role | Notes |
| --- | --- | --- |
| OWNER | `ORG_OWNER` | Station + Operations |
| ADMIN | `ORG_ADMIN` | Station + Operations |
| OPERATOR / SUPPORT / FINANCE / TECHNICIAN | same names | Station + Operations |
| HOST | `SITE_HOST` | Station membership; Operations denies all Ops capabilities (site portal uses Station `SITE_READ`+) |
| DRIVER | _(not an org role)_ | Driver journeys use subject ownership and/or `Permission.DRIVER_COMMAND` on Station fields; Operations `driverIntakeComplaint` / `driverComplaintStatus` bind to signed-in subject + active org |
| FLEET | _(not an org role)_ | Fleet GraphQL (`FleetPortalGraphQlController`, corporate allowance, reimbursement) gates with `ORG_READ` / `ORG_MANAGE` |

Also present: `PLATFORM_ADMIN` (all Station permissions; elevated on every Operations permission).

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

Every Station GraphQL query/mutation inspected under `services/station-service/.../api/graphql` calls `tenantAuthorizationService.assertAuthorized(..., Permission.*)` (or creates org with creator `ORG_OWNER`). Representative groups:

| Resource surface | Typical permissions | Controllers (examples) |
| --- | --- | --- |
| Org / members / sites / stations / credentials / tokens / commands | `ORG_*`, `MEMBER_*`, `SITE_*`, `STATION_*`, `CREDENTIAL_*`, `TOKEN_MANAGE`, `STATION_COMMAND`, `DRIVER_COMMAND`, `AUDIT_READ` | `StationGraphQlController` |
| Sessions / meters / integrity | `SESSION_READ`, `METER_READ`, `INTEGRITY_READ` | `StationTransactionGraphQlController` |
| Tariffs / receipts / refunds | `TARIFF_*`, `RECEIPT_*`, `REFUND_MANAGE` | `TariffGraphQlController`, `SessionReceiptGraphQlController`, `RefundGraphQlController` |
| Host portal | `SITE_READ` (+ host assignment checks) | `HostPortalGraphQlController` |
| Fleet / allowance / reimbursement | `ORG_READ` / `ORG_MANAGE` | `FleetPortalGraphQlController`, `CorporateAllowanceGraphQlController`, `ReimbursementGraphQlController` |
| Driver vehicles / reservations / waitlist / route | `DRIVER_COMMAND` (+ `SESSION_READ` reads) | `DriverVehicleGraphQlController`, `ReservationGraphQlController`, `WaitlistGraphQlController`, `RoutePlannerGraphQlController` |

Authorization Service token lifecycle is exposed through Station GraphQL (`TOKEN_MANAGE`), not a separate org-role matrix.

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
# Station
cd services/station-service
./mvnw -Dtest=RolePermissionMatrixTests,HostPortalQueryServiceTests test
# → RolePermissionMatrixTests 5/0/0; HostPortalQueryServiceTests 5/0/0

# Operations
cd services/operations-service
./mvnw -Dtest=OperationsPermissionMatrixTests,OperationsJwtHttpAcceptanceTests test
# → OperationsPermissionMatrixTests 4/0/0; OperationsJwtHttpAcceptanceTests 36/0/0
```

Artifacts: `/opt/cursor/artifacts/eng-202-08-station-matrix.log`, `/opt/cursor/artifacts/eng-202-08-ops-matrix.log`

## Changes in this delivery

- `RolePermissionMatrixTests` — locks Station role×permission matrix
- `OperationsPermissionMatrixTests` — locks Operations permission×role grants/denials including `SITE_HOST`
- Evidence document

## Limitations

- No `DRIVER` or `FLEET` organization membership role exists; mapped as subject/`DRIVER_COMMAND` and `ORG_READ`/`ORG_MANAGE` respectively.
- Full Station Maven suite and Keycloak membership lifecycle not re-run in this slice.
- Tracker ledger deferred (exclusive writer).
- Independent human review still required.
