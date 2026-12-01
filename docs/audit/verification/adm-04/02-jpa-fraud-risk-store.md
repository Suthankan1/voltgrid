# ADM-04 — JPA fraud/risk store

- **Refs**: [#48](https://github.com/Suthankan1/voltgrid/issues/48), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #48)
- **Closes residual from**: [01-fraud-risk-foundation.md](01-fraud-risk-foundation.md) — Flyway V10 existed while runtime used `InMemoryFraudRiskStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaFraudRiskStore` on `fraud_risk_rules` / `fraud_risk_flags` |
| In-memory demotion | `InMemoryFraudRiskStore` unit-test only |
| Adverse actions | Remains `AdverseActionMode.DISABLED` |

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=JpaFraudRiskStoreIntegrationTests,FraudRiskServiceTests,FraudRiskMigrationTests test
```

## Not claimed

- Automatic adverse decisions / live PAY-AUTH signal wiring
- Closure of #48 / #64
