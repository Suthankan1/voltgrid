# INT-01 — OCPI tip regression (fixtures only)

Dated 2026-12-02 (Asia/Colombo). Refs [#45](https://github.com/Suthankan1/voltgrid/issues/45) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #45).

Original cells [01-…](01-ocpi-readiness.md), [02-…](02-jpa-ocpi-store.md), [03-…](03-ocpi-graphql-surface.md). Re-verifies sandbox credentials/version negotiation on current `main` with **fixtures only** — **no partner claims**, **gates DISABLED** (`OcpiActivationMode.DISABLED`, `live_sync_authorized=false`, empty live modules). `CommercialActivationGate` stays unwired.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `8082ade4a9483377ab5412bda52106b2b507d610` (`8082ade4` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema live gate false + empty live modules | Flyway `V51__ocpi_readiness_foundation.sql` | `OcpiMigrationTests` + static gate |
| Sandbox negotiate; reject live sync | `OcpiReadinessService` / `OcpiCredentialHandshake` | `OcpiReadinessServiceTests` |
| GraphQL status + sandbox mutation | `ocpiStatus` / `negotiateSandboxOcpiCredentials` | `OcpiGraphQlControllerTests` |
| Operator policy mirrors DISABLED | `ocpi-policy.ts` | `ocpi-policy.test.mjs` |
| Fixture documents non-claims | `tests/fixtures/int-01/ocpi-sandbox-handshake.fixture.json` | Static gate JSON checks |

## Automated evidence

```bash
python3 tests/infrastructure/verify-int-01-ocpi-contract.py

cd services/station-service
./mvnw -Dtest=OcpiReadinessServiceTests,OcpiGraphQlControllerTests,OcpiMigrationTests test

cd apps/operator-web
node --test tests/ocpi-policy.test.mjs
```

## Coordination

- Avoids open `#308` `#316` `#319` `#321` `#322` `#324` `#327` `#334` `#335` `#337`–`#348`.
- Avoids Worker B HOST-01 `#348` / PAY-01 `#345` and Worker C FLT-01 / DRV-10 `#346` / AUTH-01 `#342`.
- Fixtures/docs/static gate only — does not enable partner traffic.

## Explicit non-claims

- Partner conformance / live OCPI module sync
- Locations/Tariffs/Tokens/Sessions/CDRs/Commands exchange
- Closure of #45 / #64
- `CommercialActivationGate` (remains unwired; gates DISABLED)
