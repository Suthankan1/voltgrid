# ADM-05 — settlement export tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#47](https://github.com/Suthankan1/voltgrid/issues/47) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #47).

Original cells [01-…](01-settlement-export-foundation.md), [02-…](02-jpa-settlement-store.md), [03-…](03-settlement-export-graphql-surface.md). Re-verifies immutable period snapshots + bounded CSV export and **gates DISABLED** (`RoamingExportMode.DISABLED`; `ROAMING_PARTNER` create/export rejected; totals never invent missing revenue).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `8082ade4a9483377ab5412bda52106b2b507d610` (`#361`–`#365` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema snapshots/exports | Flyway `V39__settlement_export_foundation.sql` | Migration tests |
| Roaming export DISABLED | `SettlementExportService.ROAMING_EXPORT_MODE` | Unit + GraphQL |
| No invented revenue | Source-line totals + missing_source_count | Service tests |
| Bounded CSV | `MAX_EXPORT_ROWS` + formula-safe cells | Export path |
| Operator policy mirror | `settlement-export-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-adm-05-settlement-export-contract.py

cd services/station-service
./mvnw -Dtest=SettlementExportServiceTests,SettlementExportMigrationTests,SettlementExportGraphQlControllerTests,JpaSettlementStoreIntegrationTests test

cd apps/operator-web
node --test tests/settlement-export-policy.test.mjs
```

## Coordination

- Avoids open PRs including DRV-09 / AUTH-02 / HOST-02 peer lanes and `#308`, `#319`–`#322`, `#324`, `#334`, `#337`, `#339`–`#340`, `#342`, `#347`, `#349`, `#353`, `#359`–`#360`, `#364`, `#366`–`#367`, `#369`–`#372`.

## Explicit non-claims

- Finance-approved statement reconciliation
- Roaming/OCPI partner settlement export
- Closure of #47 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
