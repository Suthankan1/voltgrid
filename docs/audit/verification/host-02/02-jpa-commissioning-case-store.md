# HOST-02 — JPA commissioning case store

- **Refs**: [#39](https://github.com/Suthankan1/voltgrid/issues/39), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #39)
- **Closes residual from**: [01-commissioning-foundation.md](01-commissioning-foundation.md) — Flyway V35 existed while runtime used `InMemoryCommissioningCaseStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaCommissioningCaseStore` on `commissioning_cases` + `commissioning_evidence` |
| In-memory demotion | `InMemoryCommissioningCaseStore` unit-test only |
| Gates | `CommissioningActivationGate` retained; `CommercialActivationGate` remains separately disabled |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaCommissioningCaseStoreIntegrationTests,CommissioningCaseServiceTests,CommissioningCaseMigrationTests test
```

## Not claimed

- Blob storage / physical commissioning; closure of #39/#64
