# OPS-06 Verification

Verification evidence for **OPS-06: Predictive / anomaly maintenance** ([Issue #60](https://github.com/Suthankan1/voltgrid/issues/60)).

## Reports

- [01-predictive-maintenance-foundation.md](01-predictive-maintenance-foundation.md) — Shadow-mode rule alerts; `AutomatedShutdownMode.DISABLED`.
- [02-jpa-anomaly-alert-store.md](02-jpa-anomaly-alert-store.md) — Durable JPA store on V12; shutdown remains DISABLED.
- [03-anomaly-graphql-surface.md](03-anomaly-graphql-surface.md) — GraphQL status/alerts; `automatedShutdownAllowed` always false.
- [04-predictive-maintenance-tip-regression.md](04-predictive-maintenance-tip-regression.md) — Tip re-verification; automated shutdown remains DISABLED.
