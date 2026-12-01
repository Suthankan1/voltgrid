# FLT-03 — JPA reimbursement store

- **Refs**: [#43](https://github.com/Suthankan1/voltgrid/issues/43), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #43)
- **Closes residual from**: [01-reimbursement-foundation.md](01-reimbursement-foundation.md) — Flyway V41 existed while runtime used `InMemoryReimbursementStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaReimbursementStore` on `fleet_reimbursement_policies` + `fleet_reimbursement_claims` |
| In-memory demotion | `InMemoryReimbursementStore` unit-test only |
| Payout gate | Remains `ReimbursementPayoutMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaReimbursementStoreIntegrationTests,ReimbursementServiceTests,ReimbursementMigrationTests test
```

## Not claimed

- Automatic bank transfer payout; closure of #43/#64
