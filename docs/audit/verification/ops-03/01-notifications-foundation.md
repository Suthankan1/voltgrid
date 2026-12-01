# OPS-03 notifications foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#37](https://github.com/Suthankan1/voltgrid/issues/37).

## Scope

1. Flyway `V9__notification_outbox_foundation.sql` — preferences + outbox tables.
2. `NotificationDispatchService` — opt-in required, idempotent outbox, payload redaction, `SENT_LOCAL` via sandbox capture only.
3. `PaidMessagingProviderMode.DISABLED` — no email/SMS/push provider calls.

Partner APIs, OCPI, payments, and `CommercialActivationGate` remain disabled.

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=NotificationDispatchServiceTests,NotificationOutboxMigrationTests test
# BUILD SUCCESS
```

## Not claimed

- Real provider onboarding / paid sends
- Closure of #37
