# INT-04 Plug & Charge — tip regression

Dated 2026-12-02 (Asia/Colombo). Product foundation residual for [#61](https://github.com/Suthankan1/voltgrid/issues/61) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #61).

Tip-refreshes [01-plug-and-charge-readiness.md](01-plug-and-charge-readiness.md), [02-jpa-plug-and-charge-store.md](02-jpa-plug-and-charge-store.md), and [03-plug-and-charge-graphql-surface.md](03-plug-and-charge-graphql-surface.md) on current `main`: Flyway V4 + `JpaPlugAndChargeStore` remain the durable sandbox certificate path, and `PlugAndChargeActivationMode.DISABLED` continues to block production activation and certificate issuance claims. Partner/OCPI/payment/`CommercialActivationGate` remain **DISABLED**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `07751620` (post `#375` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema | Flyway `V4__plug_and_charge_readiness_foundation.sql` | Migration tests |
| Durable store | `JpaPlugAndChargeStore` | Integration tests |
| Activation DISABLED | `PlugAndChargeReadinessService.ACTIVATION_MODE` | Unit + GraphQL fail-closed |
| GraphQL surface | `plugAndChargeStatus` / sandbox register / `activatePlugAndChargeProduction` | Controller tests |
| Operator policy mirror | `plug-and-charge-policy.ts` | Node test |
| Live / commercial gates | Stay DISABLED — no production PnC | Explicit non-claim |

## Automated evidence

```bash
cd services/authorization-service
./mvnw -Dtest=PlugAndChargeReadinessServiceTests,JpaPlugAndChargeStoreIntegrationTests,PlugAndChargeMigrationTests test

cd ../station-service
./mvnw -Dtest=PlugAndChargeGraphQlControllerTests test

cd ../../apps/operator-web
node --test tests/plug-and-charge-policy.test.mjs

python3 tests/infrastructure/verify-int04-plug-and-charge-contract.py
```

## Coordination

- Avoids open peers (`#376`/`#377`/`#379`/`#380`/`#386`/`#390` and other tip PRs).
- Skips DRV-* / ENR-03 / MIC-01 per Lead.

## Not claimed

- Closure of [#61](https://github.com/Suthankan1/voltgrid/issues/61) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Production Plug & Charge activation / certificate issuance
- Live ISO 15118 session authorization
- Partner/OCPI/payment/`CommercialActivationGate` enablement
