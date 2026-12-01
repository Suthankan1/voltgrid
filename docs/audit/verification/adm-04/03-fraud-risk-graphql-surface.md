# ADM-04 fraud/risk GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#48](https://github.com/Suthankan1/voltgrid/issues/48) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Queries `fraudRiskStatus` and `fraudRiskQueue`.
2. Mutations `upsertFraudRiskRule`, `evaluateFraudRisk`, and `reviewFraudRiskFlag`.
3. `AdverseActionMode` stays DISABLED; `adverseActionApplied` always false; evidence redaction remains server-side.
4. Tenant-scoped via active organization context.

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=FraudRiskGraphQlControllerTests,FraudRiskServiceTests test
# BUILD SUCCESS
```

## Not claimed

- Automatic blocking / adverse action policy
- Closure of #48 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
