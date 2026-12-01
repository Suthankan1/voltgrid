# PAY-02 Licensed gateway foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#26](https://github.com/Suthankan1/voltgrid/issues/26).

## Scope

1. Flyway `V56__licensed_gateway_foundation.sql` — sandbox intents for two options (`HOSTED_CARD_CHECKOUT`, `BANK_ACCOUNT_REDIRECT`); `live_capture_authorized=false`; no PAN/CVV columns.
2. `LicensedGatewayService` — idempotent create, signed sandbox callbacks (success/decline/cancel/timeout), amount/currency mismatch → `UNCERTAIN_SANDBOX`; reject forged signatures.
3. `GatewayLiveMode.DISABLED`.
4. Operator-web `gateway-policy` mirrors the gate.

Real payments / partner / OCPI / `CommercialActivationGate` stay disabled. Synthetic adapters are **not** licensed-provider evidence.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=LicensedGatewayServiceTests,LicensedGatewayMigrationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/gateway-policy.test.mjs
# pass
```

## Not claimed

- Licensed Sri Lankan provider selection/approval
- Production credentials or live capture
- Closure of #26
