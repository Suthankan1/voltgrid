# PAY-07 promotions — tip regression

Dated 2026-12-02 (Asia/Colombo). Product foundation residual for [#51](https://github.com/Suthankan1/voltgrid/issues/51) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #51).

Tip-refreshes [01-promotion-foundation.md](01-promotion-foundation.md), [02-jpa-promotion-store.md](02-jpa-promotion-store.md), and [03-promotion-graphql-surface.md](03-promotion-graphql-surface.md) on current `main`: Flyway V52 + `JpaPromotionStore` remain the durable path, sandbox publish + disclosure stay available, and `PromotionApplicationMode.DISABLED` continues to block live session application and historic bill mutation. Partner/OCPI/payment/`CommercialActivationGate` remain **DISABLED**. No live payments.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `57cc3133` (post `#375` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema | Flyway `V52__promotion_foundation.sql` | Migration tests |
| Durable store | `JpaPromotionStore` | Integration tests |
| Live apply DISABLED | `PromotionService.APPLICATION_MODE` | Unit + GraphQL |
| Sandbox publish only | `publishSandboxPromotion` | GraphQL surface |
| Operator policy mirror | `promotion-policy.ts` | Node test |
| Live / commercial gates | Stay DISABLED — no live payments | Explicit non-claim |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=PromotionServiceTests,JpaPromotionStoreIntegrationTests,PromotionGraphQlControllerTests,PromotionMigrationTests test

cd ../../apps/operator-web
node --test tests/promotion-policy.test.mjs

python3 tests/infrastructure/verify-pay07-promotions-contract.py
```

## Coordination

- Avoids open peers (`#376`/`#377`/`#379`/`#380`/`#386` and other tip PRs).
- Skips DRV-* / ENR-03 / MIC-01 per Lead.

## Not claimed

- Closure of [#51](https://github.com/Suthankan1/voltgrid/issues/51) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Live discount / idle / off-peak application to sessions
- Historic bill mutation
- Partner/OCPI/payment/`CommercialActivationGate` enablement
