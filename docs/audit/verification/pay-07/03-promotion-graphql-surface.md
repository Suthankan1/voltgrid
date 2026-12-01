# PAY-07 promotion GraphQL surface

Dated 2026-12-01 (Asia/Colombo). GraphQL product surface for [#51](https://github.com/Suthankan1/voltgrid/issues/51).

## Scope

1. Queries: `promotionStatus`, `promotionRules`, `promotionRule`.
2. Mutation: `publishSandboxPromotion` with mandatory disclosure.
3. `PromotionApplicationMode.DISABLED` — `liveApplicationAuthorized` always false; no historic bill mutation.
4. Also closes incomplete `RequestRefundInput` on the main lineage so schema parses.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=PromotionGraphQlControllerTests test
```

## Not claimed

- Live discount application
- Closure of #51
