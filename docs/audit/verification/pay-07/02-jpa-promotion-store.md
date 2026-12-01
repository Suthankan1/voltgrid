# PAY-07 — JPA promotion store

- **Refs**: [#51](https://github.com/Suthankan1/voltgrid/issues/51), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #51)
- **Closes residual from**: [01-promotion-foundation.md](01-promotion-foundation.md) — Flyway V52 existed while runtime used `InMemoryPromotionStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaPromotionStore` on `promotion_rules` |
| In-memory demotion | `InMemoryPromotionStore` unit-test only |
| Live gate | Remains `PromotionApplicationMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaPromotionStoreIntegrationTests,PromotionServiceTests,PromotionMigrationTests test
```

## Not claimed

- Live session bill mutation; closure of #64
