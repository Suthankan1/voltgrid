# VG-202 / SEC-04 denied-action audit — tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#4](https://github.com/Suthankan1/voltgrid/issues/4), [#16](https://github.com/Suthankan1/voltgrid/issues/16), and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #4 / #16).

Original cells [#110](https://github.com/Suthankan1/voltgrid/pull/110) / [07-…](07-denied-action-audit-production-paths.md) and Ops forward inventory [13-…](13-operations-denied-audit-inventory.md). Re-verifies production denial paths still call `recordDeniedEvent` (`REQUIRES_NEW`) and that Operations still forwards tenant denials to Station ingest. Adds a static Mac gate so wiring cannot silently regress to unit-only stubs.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `d479615b04015ca1207ae4a162098d2a0bba8928` (`#328` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Station GraphQL tenant denial | `StationGraphQlExceptionHandler.handleAccessDenied` → `recordDeniedEvent` | `recordsDeniedAdministrativeAuditThroughGraphQlExceptionHandler` + IT |
| Station organization-access 403 | `OrganizationAccessController` → `ORGANIZATION_ACCESS_DENIED` | `OrganizationAccessDeniedAuditTests` |
| Denied row survives outer rollback | `AdministrativeAuditService.recordDeniedEvent` `Propagation.REQUIRES_NEW` | `deniedAuditSurvivesOuterTransactionRollback` |
| Ops → Station denied ingest | `DeniedAuditClient` posts `OPERATIONS_TENANT_ACCESS_DENIED` to `/api/operator/denied-audit` | `DeniedAuditControllerTests` + Ops status denial tests |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=DeniedAdministrativeAuditIntegrationTests,OrganizationAccessDeniedAuditTests,DeniedAuditControllerTests,AdministrativeAuditServiceTests,StationGraphQlControllerTests#recordsDeniedAdministrativeAuditThroughGraphQlExceptionHandler test

cd ../operations-service
./mvnw -Dtest=StationStatusDeniedAuditTests test

python3 tests/infrastructure/verify-vg202-denied-audit-contract.py
```

## Coordination

- Avoids `#308` OPS-01 UI, `#314`–`#316` / `#319` / `#321`–`#322` / `#324` / `#326`–`#330`.
- Avoids Worker A alert-delivery lane and Worker C IaC / Trivy lanes.

## Not claimed

- Retention / legal-hold / purge of `administrative_audit_events` (#18)
- Closure of #4 / #16 / #64
- Managed Redis/Postgres session service
