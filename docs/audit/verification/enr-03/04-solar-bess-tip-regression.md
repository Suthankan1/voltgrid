# ENR-03 — solar/BESS tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#62](https://github.com/Suthankan1/voltgrid/issues/62) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #62).

Original cells [01-…](01-solar-bess-foundation.md), [02-…](02-jpa-solar-bess-store.md), [03-…](03-solar-bess-graphql-surface.md). Re-verifies telemetry ingest + shadow optimization and **gates DISABLED** (`SolarBessDispatchMode.DISABLED`; `liveInverterDispatchAllowed`/`liveDispatchAuthorized` always false). No live inverter/partner setpoint.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `07751620e1dd3ac81eeb2e15bccb719a89954b0c` (`#387` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema snapshots/plans | Flyway `V48__solar_bess_foundation.sql` | Migration tests |
| Dispatch DISABLED | `SolarBessService.DISPATCH_MODE` | Unit + GraphQL |
| No live inverter dispatch | Status/plan hard-code false | GraphQL asserts |
| Safe fallback on stale | Service + policy | Unit + node test |
| Operator policy mirror | `solar-bess-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-enr-03-solar-bess-contract.py

cd services/station-service
./mvnw -Dtest=SolarBessServiceTests,SolarBessMigrationTests,SolarBessGraphQlControllerTests,JpaSolarBessStoreIntegrationTests test

cd apps/operator-web
node --test tests/solar-bess-policy.test.mjs
```

## Coordination

- Avoids open PRs including `#382`, `#384`–`#386`, `#388`, `#391` and peer AUTH-02 / inventory lanes. Skips MIC-01 until ENR-03 lands.

## Explicit non-claims

- Live inverter / storage partner control
- Closure of #62 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
