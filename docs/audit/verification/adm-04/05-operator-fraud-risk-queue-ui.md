# ADM-04 operator fraud risk queue UI

Dated 2026-12-02 (Asia/Colombo). Operator Web risk review chrome for [#48](https://github.com/Suthankan1/voltgrid/issues/48) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. `/risk` workspace route with primary nav entry ("Risk review").
2. Operations GraphQL `OperatorFraudRiskQueue` fetch (`fraudRiskStatus` + `fraudRiskQueue`).
3. Fail-closed adverse-action presentation — `AdverseActionMode` stays DISABLED even if GraphQL claims ENABLED.
4. Empty vs unavailable vs live queue states without inventing flags.
5. Focused unit tests; GraphQL fixture coverage for shell/cross-browser.

## Evidence

```bash
cd apps/operator-web
node --test tests/fraud-risk-model.test.mjs tests/fraud-risk-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs
# pass
```

## Not claimed

- Review decision mutation chrome
- Automatic adverse account/session actions
- Closure of #48 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
