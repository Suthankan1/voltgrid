# ENR-04 — V2G / demand-response tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#63](https://github.com/Suthankan1/voltgrid/issues/63) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #63).

Original cells [01-…](01-v2g-demand-response-foundation.md), [02-…](02-jpa-v2g-store.md), [03-…](03-v2g-graphql-surface.md). Re-verifies opt-in/compatibility enrollments and **gates DISABLED** (`V2gActivationMode.DISABLED`; `gridExportAuthorized`/`gridExportAllowed` always false; no live bidirectional dispatch). No live grid export.

Note: coordinator label "ENR-02 V2G" maps to in-repo **ENR-04** (ENR-02 is smart charging).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `8082ade4a9483377ab5412bda52106b2b507d610` (`#361`–`#365` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema enrollments | Flyway `V49__v2g_demand_response_foundation.sql` | Migration tests |
| Activation DISABLED | `V2gService.ACTIVATION_MODE` | Unit + GraphQL |
| No grid export | Status/enrollment hard-code false | GraphQL asserts |
| No bidirectional dispatch | Status view hard-codes false | GraphQL asserts |
| Operator policy mirror | `v2g-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-enr-04-v2g-contract.py

cd services/station-service
./mvnw -Dtest=V2gServiceTests,V2gMigrationTests,V2gGraphQlControllerTests,JpaV2gStoreIntegrationTests test

cd apps/operator-web
node --test tests/v2g-policy.test.mjs
```

## Coordination

- Avoids open PRs including DRV-09 (Worker A `#372`) / AUTH-02 (Worker C) and `#308`, `#319`–`#322`, `#324`, `#334`, `#337`, `#339`–`#340`, `#342`, `#347`, `#349`, `#353`, `#359`–`#360`, `#366`–`#367`, `#369`–`#373`.

## Explicit non-claims

- Utility program activation / live grid export
- Bidirectional hardware control
- Closure of #63 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
