# SEC-04 — Operations denied-audit inventory (Refs #16)

- Date: 2026-12-01 (Asia/Colombo)
- Base: main `0bc760e` (after #127/#128)
- Refs: [#16](https://github.com/Suthankan1/voltgrid/issues/16) only (do not reopen)
- Also supports SEC-02 residual evidence for Ops-local tenant denial (Refs #14)

## Denial path inventory

| Path | Behavior | Audit evidence |
| --- | --- | --- |
| Ops `OperatorApiSecurityFilter` membership 403 | Calls Station `GET /api/operator/organization-access` | Station `ORGANIZATION_ACCESS_DENIED` via `OrganizationAccessController` (existing #110) |
| Ops GraphQL foreign `organizationId` | `StationStatusGraphQlController.authorizedOrganization` | Forwards `OPERATIONS_TENANT_ACCESS_DENIED` to Station `POST /api/operator/denied-audit` (this slice) |
| Station GraphQL / organization-access denials | Existing handlers | `StationGraphQlExceptionHandler` / `OrganizationAccessController` |

## Change

- Station: `DeniedAuditController` authenticated ingest → `AdministrativeAuditService.recordDeniedEvent` (`REQUIRES_NEW`).
- Operations: `DeniedAuditClient` + bearer token context; foreign-org GraphQL denial posts before 403.

## Tests

```bash
# Station
./mvnw -Dtest=DeniedAuditControllerTests,OrganizationAccessDeniedAuditTests test
# Operations
./mvnw -Dtest=StationStatusDeniedAuditTests,OperationsJwtHttpAcceptanceTests test
```

## Not claimed

- Retention / legal-hold / purge of `administrative_audit_events` (#18 / counsel).
- Ops dual-process membership revoke — see [15-operations-dual-context-membership-revoke.md](15-operations-dual-context-membership-revoke.md).
- Closure of #14/#16.
