# PAY-01 — versioned tariff tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#24](https://github.com/Suthankan1/voltgrid/issues/24) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #24).

Original cells [01-…](01-versioned-tariff-engine-foundation.md) and [02-…](02-tariff-quote-graphql-surface.md). Re-verifies LKR versioned tariffs, immutable quote snapshots, EVSE>SITE>ORG selection, and **gates DISABLED** (`paymentCaptureEnabled=false`; `CommercialActivationGate` unwired). No live payments.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `58408e19c874701706f3fbc3acf56cddbfbeb931` (current `main` tip) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema LKR + append-only quotes | Flyway `V30__versioned_tariff_engine_foundation.sql` | Migration tests + static gate |
| Deterministic bill math | `TariffBillCalculator` HALF_UP_SCALE_2 | Unit tests |
| Scope precedence | `TariffVersionSelector` EVSE > SITE > ORG | Unit tests |
| Immutable publish | `TariffVersionLifecycleService` | Unit tests |
| Quote freeze | `TariffQuoteService` + GraphQL `createTariffQuote` | Quote + GraphQL tests |
| Payment capture DISABLED | `TariffQuoteView.from` hard-codes `false` | Static + GraphQL assert |

## Automated evidence

```bash
python3 tests/infrastructure/verify-pay-01-tariff-contract.py

cd services/station-service
./mvnw -Dtest=TariffBillCalculatorTests,TariffVersionSelectorTests,TariffVersionLifecycleServiceTests,TariffQuoteServiceTests,VersionedTariffEngineMigrationTests,TariffGraphQlControllerTests test
```

## Coordination

- Avoids open PRs `#308`, `#315`–`#316`, `#319`, `#321`–`#322`, `#324`, `#327`, `#334`–`#335`, `#337`–`#344`.
- Avoids Worker A frontend (`#344`) / late-Accepted and Worker C AUTH-01 (`#342`) / DRV-10 ownership.

## Explicit non-claims

- Operator tariff editor UI
- Licensed payment capture / settlement / refunds
- Counsel-verified Sri Lankan tax instruments
- Closure of #24 / #64
