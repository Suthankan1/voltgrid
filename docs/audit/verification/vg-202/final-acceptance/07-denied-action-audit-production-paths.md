# VG-202 / SEC-04 Denied-action audit on production paths

- **Issues**: [#16](https://github.com/Suthankan1/voltgrid/issues/16), [#4](https://github.com/Suthankan1/voltgrid/issues/4)
- **Branch**: `remediation/vg-202-denied-audit-production`
- **Base**: `a43b2bde599030156a859d24019312ad00c05bf8`

## Gap

`AdministrativeAuditService.recordDeniedEvent` existed and unit tests called it, but no production authorization path invoked it. Organization switch HTTP denials returned 403 without an audit row. GraphQL `TenantAccessDeniedException` handling returned `FORBIDDEN` without recording.

## Implementation

- `StationGraphQlExceptionHandler` records a denied administrative audit event for every GraphQL `TenantAccessDeniedException`, using the authenticated actor from `SecurityContext`.
- `OrganizationAccessController` records `ORGANIZATION_ACCESS_DENIED` when organization check/switch is rejected.
- `TenantAccessDeniedException` carries event type, organization, resource and action so production callers can classify the denial.
- `recordDeniedEvent` uses `Propagation.REQUIRES_NEW` so a denied attempt still leaves an append-only row when an outer transaction rolls back.
- Membership final-owner protection throws a typed `MEMBERSHIP_DENIED` / `PROTECT_OWNER` denial.

## Tests

| Test | Result |
|---|---|
| `StationGraphQlControllerTests.recordsDeniedAdministrativeAuditThroughGraphQlExceptionHandler` | GraphQL exception handler invokes `recordDeniedEvent` |
| `DeniedAdministrativeAuditIntegrationTests.graphqlDenialPersistsDeniedAuditAndLeavesMembershipUnchanged` | Real PostgreSQL + GraphQL revoke of final owner leaves membership intact and stores `DENIED` |
| `DeniedAdministrativeAuditIntegrationTests.deniedAuditSurvivesOuterTransactionRollback` | Denied row survives outer rollback |
| `OrganizationAccessDeniedAuditTests.recordsDeniedAuditWhenOrganizationAccessIsRejected` | HTTP switch denial records audit |
| `MembershipOwnerProtectionTests` | Still asserts no SUCCESS audit for protected final-owner denials when calling the controller directly |

## Not claimed

- Runtime database role separation against a restricted DB login in this slice.
- Retention / legal-hold integration with #18.
- Full closure of #4 / #12–#16.

Tip regression after residual wave: [16-denied-action-audit-tip-regression.md](16-denied-action-audit-tip-regression.md).
