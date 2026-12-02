# ADM-01 / ADM-02 — technical foundation tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#17](https://github.com/Suthankan1/voltgrid/issues/17), [#18](https://github.com/Suthankan1/voltgrid/issues/18), and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #17 / #18).

Re-verifies Mac-testable **technical** controls already on main: counsel-unverified compliance registry + commercial activation gate (ADM-01) and privacy retention dry-run with destructive purge DISABLED (ADM-02). Synthetic fixtures / unit+IT evidence only. **No legal claims.**

Cross-links: [01-…](01-compliance-registry-foundation.md), [03-…](03-compliance-registry-graphql-surface.md), ADM-02 [01-…](../adm-02/01-pii-inventory-and-retention-dry-run.md), [03-…](../adm-02/03-privacy-retention-graphql-surface.md), [external-counsel-gates.md](../../../compliance/external-counsel-gates.md).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `ef02bd146b0ba4ef032cfa8e9db6f8e0ea169786` (`#333` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Legal sources stay unverified | `UnverifiedLegalSourceRegistry.isCounselVerified` always `false`; register rows `UNVERIFIED_BY_COUNSEL` | Unit + static gate |
| Activation gate deny defaults | `CommercialActivationGate` denies missing/unverified/expired/non-ACTIVE | `CommercialActivationGateTests` |
| Registry GraphQL surface | `complianceRegistryStatus` / `evaluateCommercialActivation` | `ComplianceRegistryGraphQlControllerTests` |
| Privacy dry-run only | `privacyRetentionStatus` purge `false`; `dryRunPublishedOutboxRetention` `rowsDeleted=false` | `PrivacyRetentionGraphQlControllerTests` |
| Operational retention fail-closed | `data-retention.enabled` / `purge-enabled` default false | `application.properties` + retention scheduler tests |

## Automated evidence

```bash
python3 tests/infrastructure/verify-adm-01-02-technical-foundation-contract.py

cd services/station-service
./mvnw -Dtest=CommercialActivationGateTests,ComplianceAuthorityRegistryMigrationTests,ComplianceRegistryGraphQlControllerTests,PrivacyRetentionGraphQlControllerTests,StationDataRetentionSchedulerDisabledByDefaultTests,StationDataRetentionIntegrationTests test
```

## Coordination

- Avoids open `#308`, `#315`–`#316`, `#319`, `#321`–`#322`, `#324`, `#326`–`#327`, `#329`–`#330`, `#333`–`#335`.
- Does not overlap Worker A timeout-matrix (`#335`) or Worker C IaC / historical ownership lanes (`#334`).

## Explicit non-claims

- Counsel verification of Sri Lankan instruments or PDPA lawful bases
- Consent versioning, DSAR export/erasure workflows, destructive personal-data purge
- Wiring `CommercialActivationGate` into live commercial HTTP/OCPP go-live
- Closure of #17 / #18 / #64
