# INT-02 roaming settlement — tip regression

Dated 2026-12-02 (Asia/Colombo). Product foundation residual for [#46](https://github.com/Suthankan1/voltgrid/issues/46) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #46).

Tip-refreshes [01-roaming-settlement-foundation.md](01-roaming-settlement-foundation.md), [02-jpa-roaming-store.md](02-jpa-roaming-store.md), and [03-roaming-settlement-graphql-surface.md](03-roaming-settlement-graphql-surface.md) on current `main`: Flyway V55 + `JpaRoamingStore` remain the durable path, sandbox CDR reconcile stays `live_settlement_authorized=false`, GraphQL status/records + `reconcileSandboxRoamingCdr` stay `ORG_READ` / `ORG_MANAGE`-gated, and both `RoamingSettlementMode.DISABLED` and `RoamingExportMode.DISABLED` continue to block live partner settlement/export. Real payments / partner live API / OCPI sync / `CommercialActivationGate` remain **DISABLED**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332` (post `#335`/`#348` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Roaming schema | Flyway `V55__roaming_settlement_foundation.sql` | CDR reconcile; live gate false |
| Durable store | `JpaRoamingStore` | `JpaRoamingStoreIntegrationTests` |
| Service | `RoamingSettlementService` — sandbox reconcile; settlement+export DISABLED | `RoamingSettlementServiceTests` |
| GraphQL surface | `roamingSettlementStatus` / CDR records + sandbox reconcile mutation | `RoamingSettlementGraphQlController` + schema |
| Operator policy mirror | `roaming-settlement-policy` settlement DISABLED; no export/pay | `roaming-settlement-policy.test.mjs` |
| Live / commercial gates | Stay DISABLED — no live partner settlement/export/OCPI/payments | Explicit non-claim |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=RoamingSettlementServiceTests,JpaRoamingStoreIntegrationTests,RoamingSettlementGraphQlControllerTests,RoamingSettlementMigrationTests test

cd ../../apps/operator-web
node --test tests/roaming-settlement-policy.test.mjs

python3 tests/infrastructure/verify-int02-roaming-settlement-contract.py
```

## Coordination

- Avoids Worker A PAY-06 (`#360`) and Worker B OPS-03 (`#361`).
- Avoids open ENR-01 (`#359`), INT-03 (`#355`), FLT/DRV peers (`#351`–`#358`).

## Not claimed

- Closure of [#46](https://github.com/Suthankan1/voltgrid/issues/46) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Live roaming settlement or partner payout
- Live roaming export / OCPI sync
- Payment / `CommercialActivationGate` enablement
