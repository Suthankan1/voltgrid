# ENR-02 — smart charging tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#58](https://github.com/Suthankan1/voltgrid/issues/58) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #58).

Original cells [01-…](01-smart-charging-foundation.md), [02-…](02-jpa-smart-charging-store.md), [03-…](03-smart-charging-graphql-surface.md). Re-verifies schedule planning/override and **gates DISABLED** (`SmartChargingDispatchMode.DISABLED`; `readinessGuaranteed`/`readinessGuaranteeAllowed` always false). No live SetChargingProfile dispatch.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `926aea895ff796a624aa873eb6ce68c070866be5` (includes `#378` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema schedules | Flyway `V46__smart_charging_schedule_foundation.sql` | Migration tests |
| Dispatch DISABLED | `SmartChargingService.DISPATCH_MODE` | Unit + GraphQL |
| No readiness guarantee | Status/schedule hard-code false | GraphQL asserts |
| Planning only | plan/override mutations | GraphQL + service |
| Operator policy mirror | `smart-charging-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-enr-02-smart-charging-contract.py

cd services/station-service
./mvnw -Dtest=SmartChargingServiceTests,SmartChargingMigrationTests,SmartChargingGraphQlControllerTests,JpaSmartChargingStoreIntegrationTests test

cd apps/operator-web
node --test tests/smart-charging-policy.test.mjs
```

## Coordination

- Avoids open PRs including OPS-07 (Worker A) / AUTH-02 (Worker C) and `#308`, `#319`–`#322`, `#324`, `#334`, `#339`–`#340`, `#342`, `#347`, `#349`, `#353`, `#359`, `#366`, `#370`, `#372`, `#374`, `#382`, `#384`.

## Explicit non-claims

- Live SetChargingProfile on hardware
- Readiness guarantees
- Closure of #58 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
