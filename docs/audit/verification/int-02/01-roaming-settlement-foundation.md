# INT-02 roaming settlement foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#46](https://github.com/Suthankan1/voltgrid/issues/46).

## Scope

1. Flyway `V55__roaming_settlement_foundation.sql` — sandbox CDR reconcile; live_settlement_authorized=false.
2. `RoamingSettlementService` — match/mismatch vs tariff snapshot; no live partner payout.
3. `RoamingSettlementMode.DISABLED` (+ existing `RoamingExportMode.DISABLED`).
4. Operator-web `roaming-settlement-policy` mirrors the gate.

Real payments / partner live API / OCPI sync / `CommercialActivationGate` stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=RoamingSettlementServiceTests,RoamingSettlementMigrationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/roaming-settlement-policy.test.mjs
# pass
```

## Not claimed

- Live roaming settlement
- Closure of #46
