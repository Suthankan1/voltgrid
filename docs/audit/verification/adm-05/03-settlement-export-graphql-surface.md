# ADM-05 settlement export GraphQL surface

Dated 2026-12-01 (Asia/Colombo). GraphQL product surface for [#47](https://github.com/Suthankan1/voltgrid/issues/47).

## Scope

1. Queries: `settlementExportStatus`, `settlementPeriodSnapshot`, `settlementExportJob`.
2. Mutations: create/close snapshot, `exportSettlementCsv` (bounded CSV).
3. `RoamingExportMode.DISABLED` — `ROAMING_PARTNER` create/export rejected with `ROAMING_EXPORT_DISABLED`.
4. Totals come only from caller-supplied ledger lines; missing references are counted, never invented.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=SettlementExportGraphQlControllerTests test
```

## Not claimed

- Finance-approved statement reconciliation
- Roaming/OCPI settlement
- Closure of #47

Tip regression: [04-settlement-export-tip-regression.md](04-settlement-export-tip-regression.md).
