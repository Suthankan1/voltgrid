# ADM-05 settlement/reporting exports foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#47](https://github.com/Suthankan1/voltgrid/issues/47).

## Scope

1. Flyway `V39__settlement_export_foundation.sql` — immutable period snapshots + export jobs.
2. `SettlementExportService` — totals from source lines only; missing sources counted, never invent revenue.
3. CSV formula-injection mitigation; tenant isolation on export.
4. `RoamingExportMode.DISABLED` — roaming partner exports gated (INT-02).

Partner APIs, OCPI, payments, and `CommercialActivationGate` remain disabled. `AdverseActionMode` remains DISABLED.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=SettlementExportServiceTests,SettlementExportMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/settlement-export-policy.test.mjs
# pass
```

## Not claimed

- Finance-approved statement reconciliation
- Roaming partner / OCPI settlement
- Closure of #47
