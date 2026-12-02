# OPS-02 Verification

Verification evidence for **OPS-02: Incident/ticket management** ([Issue #35](https://github.com/Suthankan1/voltgrid/issues/35)).

## Reports

- [01-operational-ticket-foundation.md](01-operational-ticket-foundation.md) — Tenant-scoped intake/reference, guarded transitions; no offline→fault inference; partner/OCPI disabled.
- [02-postgres-ticket-store.md](02-postgres-ticket-store.md) — Runtime `JpaOperationalTicketStore` on Flyway V8; in-memory store demoted to unit tests.
- [03-operational-ticket-graphql-surface.md](03-operational-ticket-graphql-surface.md) — Operations GraphQL intake/transition surface; PartnerIntegrationMode DISABLED.
- [04-incident-ticket-tip-regression.md](04-incident-ticket-tip-regression.md) — Tip re-verification + Mac static gates-DISABLED contract (Refs #64).
- [05-operator-tickets-triage-ui.md](05-operator-tickets-triage-ui.md) — Operator Web `/tickets` triage queue; partner auto-intake stays DISABLED.
