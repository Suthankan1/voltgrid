# ADM-04 Verification

Verification evidence for **ADM-04: Fraud/risk controls** ([Issue #48](https://github.com/Suthankan1/voltgrid/issues/48)).

## Reports

- [01-fraud-risk-foundation.md](01-fraud-risk-foundation.md) — Versioned rules + review queue; `AdverseActionMode.DISABLED`.
- [02-jpa-fraud-risk-store.md](02-jpa-fraud-risk-store.md) — Runtime JPA store for rules/flags.
- [03-fraud-risk-graphql-surface.md](03-fraud-risk-graphql-surface.md) — GraphQL status/queue/evaluate/review; adverse action always false.
- [04-fraud-risk-tip-regression.md](04-fraud-risk-tip-regression.md) — Tip re-verification + no bulk audit export Mac gate (Refs #64).
- [05-operator-fraud-risk-queue-ui.md](05-operator-fraud-risk-queue-ui.md) — Operator Web `/risk` queue; AdverseActionMode stays DISABLED.
