# FLT-02 corporate allowances foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#42](https://github.com/Suthankan1/voltgrid/issues/42).

## Scope

1. Flyway `V38__corporate_allowance_foundation.sql` — versioned rules + append-only ledger with unique `operation_ref`.
2. `CorporateAllowanceService` — reserve/consume/release/refund; concurrent reserves cannot overspend; idempotent refs.
3. `AllowanceSettlementMode.DISABLED` — no provider payout.
4. Operator-web `corporate-allowance-policy` mirrors settlement gate.

Partner APIs, OCPI, payments, and `CommercialActivationGate` remain disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=CorporateAllowanceServiceTests,CorporateAllowanceMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/corporate-allowance-policy.test.mjs
# pass
```

## Not claimed

- Live authorization/tariff/start wiring
- Provider settlement or corporate billing agreement
- Closure of #42
