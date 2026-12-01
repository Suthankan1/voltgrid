# INT-03 partner API / webhook readiness foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#44](https://github.com/Suthankan1/voltgrid/issues/44).

## Scope

1. Flyway `V50__partner_api_readiness_foundation.sql` — sandbox clients/webhooks with live_*Authorized=false constraints.
2. `PartnerApiReadinessService` — scoped keys (fingerprints only), quotas, idempotency, webhook registration.
3. `PartnerApiActivationMode.DISABLED` — no live partner traffic or webhook delivery.
4. Operator-web `partner-api-policy` mirrors the gate.

`CommercialActivationGate`, OCPI live sync, and real payments stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=PartnerApiReadinessServiceTests,PartnerApiMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/partner-api-policy.test.mjs
# pass
```

## Not claimed

- Production partner OAuth
- Live webhook delivery
- Closure of #44
