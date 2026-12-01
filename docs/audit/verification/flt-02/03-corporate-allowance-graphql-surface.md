# FLT-02 corporate allowance GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#42](https://github.com/Suthankan1/voltgrid/issues/42) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. GraphQL `corporateAllowanceStatus`, `fleetAllowanceRules`, `fleetAllowanceAvailable`, `fleetAllowanceLedger`.
2. Mutations create / reserve / consume / release with idempotent `operationRef`.
3. `settlementMode` stays `DISABLED` — no provider payout.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=CorporateAllowanceGraphQlControllerTests,CorporateAllowanceServiceTests test
# BUILD SUCCESS
```

## Not claimed
- Live authorization/tariff/start wiring
- Provider settlement or corporate billing agreement
- Closure of #42 / #64
- Partner/OCPI/payment enablement
