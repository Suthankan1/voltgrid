# PAY-01 Verification

Verification evidence for **PAY-01: Versioned tariff engine** ([Issue #24](https://github.com/Suthankan1/voltgrid/issues/24)).

## Reports

- [01-versioned-tariff-engine-foundation.md](01-versioned-tariff-engine-foundation.md) — LKR decimal calculator, EVSE/SITE/ORG precedence, immutable quote snapshots, Flyway V30; payments/partner/`CommercialActivationGate` unwired.
- [02-tariff-quote-graphql-surface.md](02-tariff-quote-graphql-surface.md) — Station GraphQL `tariffVersions` + `createTariffQuote`; payment capture stays DISABLED.
- [03-versioned-tariff-tip-regression.md](03-versioned-tariff-tip-regression.md) — Tip re-verification; payment capture remains DISABLED (no live payments).
- [04-operator-tariff-ui.md](04-operator-tariff-ui.md) — Operator `/tariffs` chrome (fail-closed).
