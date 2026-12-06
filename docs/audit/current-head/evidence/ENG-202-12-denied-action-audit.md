# ENG-202-12 — Denied-action audit coverage

| Field | Value |
| --- | --- |
| Task | `ENG-202-12` / #589 |
| Parent | #4 |
| Tested SHA | `ba53aedf97b8f8b6ce07cf8061bf5653a4dbff13` (signed) |
| Candidate base | `7809cff0fe9413446d93f0ca8fcad63af152d75c` |
| Credit | VG-202 SEC-04 `07-denied-action-audit-production-paths.md`; Ops inventory `13-operations-denied-audit-inventory.md` |

## Acceptance mapping

| Criterion | Implementation | Evidence |
| --- | --- | --- |
| Server-derived actor | `DeniedAuditController` uses `SecurityContext.get().userId()`; request body has no actor field | New `recordsServerDerivedActorWithCorrelation…`; unauthenticated ingest 401 |
| Tenant | `organizationId` on denied event; Ops forwards active/requested org | Controller + `DeniedAuditClient.recordTenantDenial` |
| Action / target | `action`, `resourceType`, `resourceId` required on ingest; GraphQL/HTTP denials classify via `TenantAccessDeniedException` | `DeniedAdministrativeAuditIntegrationTests`; `OrganizationAccessDeniedAuditTests` |
| Correlation | Optional `correlationId` persisted when provided | New controller assertion with `corr-eng-202-12` |
| Without secrets | Body carries reason strings only; bearer used for auth to Station, not stored in audit payload | `DeniedAuditClient` body map; contract script |
| Ops → Station path | Permission/tenant denials forward to `/api/operator/denied-audit` | `StationStatusDeniedAuditTests`; Ops JWT foreign-org audit forwarding |

## Commands

```sh
cd services/station-service
./mvnw -Dtest=DeniedAuditControllerTests,OrganizationAccessDeniedAuditTests,DeniedAdministrativeAuditIntegrationTests test
# → DeniedAuditControllerTests 3/0/0; OrganizationAccessDeniedAuditTests 1/0/0; DeniedAdministrativeAuditIntegrationTests 2/0/0

cd services/operations-service
./mvnw -Dtest=StationStatusDeniedAuditTests,OperationsJwtHttpAcceptanceTests test
# → 1 + 36 / 0 / 0

python3 tests/infrastructure/verify-vg202-denied-audit-contract.py
# → VG-202/SEC-04 denied-action audit production-path contract OK.
```

Artifacts: `/opt/cursor/artifacts/eng-202-12-station-denied-audit.log`, `eng-202-12-ops-denied-audit.log`, `eng-202-12-denied-audit-contract.log`

## Changes in this delivery

- `DeniedAuditControllerTests` — server-derived actor + correlation coverage
- Evidence document

## Limitations

- Not every GraphQL field’s denial path re-listed here; contract script + production-path inventory cover the SEC-04 surface.
- Tracker ledger deferred (exclusive writer).
- Independent human review still required.
