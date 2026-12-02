# FLT-02 corporate allowances — tip regression

Dated 2026-12-02 (Asia/Colombo). Product foundation residual for [#42](https://github.com/Suthankan1/voltgrid/issues/42) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #42).

Tip-refreshes [01-corporate-allowance-foundation.md](01-corporate-allowance-foundation.md), [02-jpa-allowance-store.md](02-jpa-allowance-store.md), and [03-corporate-allowance-graphql-surface.md](03-corporate-allowance-graphql-surface.md) on current `main`: Flyway V38 + `JpaAllowanceStore` remain the durable path, GraphQL status/rules/available/ledger + create/reserve/consume/release stay `ORG_READ` / `ORG_MANAGE`-gated with idempotent `operationRef`, and `AllowanceSettlementMode.DISABLED` continues to block provider payout. Commercial / partner / OCPI / payment gates remain **DISABLED**. No live authorization/tariff/start wiring or corporate billing claim.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332` (post `#344`/`#345` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Allowance schema | Flyway `V38__corporate_allowance_foundation.sql` | rules + append-only ledger / `operation_ref` |
| Durable store | `JpaAllowanceStore` | `JpaAllowanceStoreIntegrationTests` |
| Service | `CorporateAllowanceService` — reserve/consume/release/refund; no overspend; settlement DISABLED | `CorporateAllowanceServiceTests` |
| GraphQL surface | `corporateAllowanceStatus` / rules / available / ledger + create/reserve/consume/release | `CorporateAllowanceGraphQlController` + schema |
| Operator policy mirror | `corporate-allowance-policy` settlement DISABLED | `corporate-allowance-policy.test.mjs` |
| Live / commercial gates | Stay DISABLED — no provider payout / OCPI / `CommercialActivationGate` | Explicit non-claim |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=CorporateAllowanceServiceTests,JpaAllowanceStoreIntegrationTests,CorporateAllowanceGraphQlControllerTests,CorporateAllowanceMigrationTests test

cd ../../apps/operator-web
node --test tests/corporate-allowance-policy.test.mjs

python3 tests/infrastructure/verify-flt02-corporate-allowance-contract.py
```

## Coordination

- Avoids Worker A INT-01 (`#349`) and Worker B ADM-03 (`#350`).
- Avoids open peer lanes (`#308`/`#316`/`#319`/`#322`/`#327`/`#334`/`#337`/`#340`/`#342`/`#346`/`#351`).

## Not claimed

- Closure of [#42](https://github.com/Suthankan1/voltgrid/issues/42) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Live authorization/tariff/start wiring
- Provider settlement or corporate billing agreement
- Partner/OCPI/payment/`CommercialActivationGate` enablement
