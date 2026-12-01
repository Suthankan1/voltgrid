# FLT-03 reimbursement foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#43](https://github.com/Suthankan1/voltgrid/issues/43).

## Scope

1. Flyway `V41__reimbursement_claim_foundation.sql` — policies + claims with unique evidence.
2. `ReimbursementService` — submit/review/approve/adjust/reject/export; policy snapshot; half-up amount calc.
3. `ReimbursementPayoutMode.DISABLED` — accounting export only; no automatic bank/payroll payout.
4. Operator-web `reimbursement-policy` mirrors the gate.

Partner/OCPI/payments/`CommercialActivationGate`/`RoamingExportMode`/`ChargerConfirmedReservationMode` stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=ReimbursementServiceTests,ReimbursementMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/reimbursement-policy.test.mjs
# pass
```

## Not claimed

- Bank/payroll payout
- Finance UI shell
- Closure of #43
