# PAY-07 promotions foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#51](https://github.com/Suthankan1/voltgrid/issues/51).

## Scope

1. Flyway `V52__promotion_foundation.sql` — sandbox rules with disclosure; live_application_authorized=false.
2. `PromotionService` — publish off-peak / idle / percent rules; no historic bill mutation.
3. `PromotionApplicationMode.DISABLED` — no live session application.
4. Operator-web `promotion-policy` mirrors the gate.

Real payments / partner / OCPI / `CommercialActivationGate` stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=PromotionServiceTests,PromotionMigrationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/promotion-policy.test.mjs
# pass
```

## Not claimed

- Live discount application
- Closure of #51
