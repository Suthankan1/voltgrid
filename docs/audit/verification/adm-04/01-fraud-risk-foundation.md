# ADM-04 fraud/risk controls foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#48](https://github.com/Suthankan1/voltgrid/issues/48).

## Scope

1. Flyway `V10__fraud_risk_review_foundation.sql` — versioned rules + review-queue flags.
2. `FraudRiskService` — explainable flags; idempotent retries not treated as duplicates; evidence redaction.
3. Manual review decisions only; `AdverseActionMode.DISABLED` (no automatic adverse action).
4. Operator-web `fraud-risk-policy` mirrors gates.

Partner APIs, OCPI, payments, and `CommercialActivationGate` remain disabled.

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=FraudRiskServiceTests,FraudRiskMigrationTests,OperationsServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/fraud-risk-policy.test.mjs
# pass
```

## Not claimed

- Approved detection precision study / automatic blocking policy
- Live PAY/AUTH signal wiring
- Closure of #48
