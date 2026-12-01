# FLT-02 — JPA corporate allowance store

- **Refs**: [#42](https://github.com/Suthankan1/voltgrid/issues/42), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #42)
- **Closes residual from**: [01-corporate-allowance-foundation.md](01-corporate-allowance-foundation.md) — Flyway V38 existed while runtime used `InMemoryAllowanceStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaAllowanceStore` on `fleet_allowance_rules` + `fleet_allowance_ledger` |
| In-memory demotion | `InMemoryAllowanceStore` unit-test only |
| Settlement gate | Remains `AllowanceSettlementMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaAllowanceStoreIntegrationTests,CorporateAllowanceServiceTests,CorporateAllowanceMigrationTests test
```

## Not claimed

- Provider payout / corporate billing; closure of #42/#64
