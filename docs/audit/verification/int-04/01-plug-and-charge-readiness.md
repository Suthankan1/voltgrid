# INT-04 Plug & Charge readiness foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#61](https://github.com/Suthankan1/voltgrid/issues/61).

## Scope

1. Flyway `V4__plug_and_charge_readiness_foundation.sql` — contract/device certificate metadata with `production_activated=false` constraint.
2. `PlugAndChargeReadinessService` — sandbox register/verify/rotate; rejects wrong identity, untrusted issuer, expiry, revocation.
3. `PlugAndChargeActivationMode.DISABLED` — no production activation or certificate issuance claim.
4. Operator-web `plug-and-charge-policy` mirrors the gate.

Partner/OCPI/payments/`CommercialActivationGate` and other gated modes stay disabled.

## Evidence

```bash
cd services/authorization-service
./mvnw -Dtest=PlugAndChargeReadinessServiceTests,PlugAndChargeMigrationTests,AuthorizationServiceApplicationTests test
# BUILD SUCCESS

cd apps/operator-web
node --test tests/plug-and-charge-policy.test.mjs
# pass
```

## Not claimed

- ISO 15118 production conformance
- OEM/PKI partner activation
- Closure of #61
