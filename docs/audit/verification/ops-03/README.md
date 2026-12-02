# OPS-03 Verification

Verification evidence for **OPS-03: Notifications** ([Issue #37](https://github.com/Suthankan1/voltgrid/issues/37)).

## Reports

- [01-notifications-foundation.md](01-notifications-foundation.md) — Preferences/consent + local-capture outbox; paid providers DISABLED.
- [02-postgres-notification-store.md](02-postgres-notification-store.md) — Runtime JPA preference/outbox stores on Flyway V9; in-memory demoted to unit tests.
- [03-notification-graphql-surface.md](03-notification-graphql-surface.md) — GraphQL status/outbox/dispatch; paid providers DISABLED; SENT_LOCAL sandbox only.
- [04-notifications-tip-regression.md](04-notifications-tip-regression.md) — Tip re-verification; paid providers remain DISABLED.
- [05-notification-outbox-ui-wire.md](05-notification-outbox-ui-wire.md) — Operator `/admin/notifications` outbox chrome (fail-closed).
