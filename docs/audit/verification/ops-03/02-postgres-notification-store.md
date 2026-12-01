# OPS-03 — PostgreSQL notification preference and outbox stores

- **Refs**: [#37](https://github.com/Suthankan1/voltgrid/issues/37), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #37)
- **Closes residual from**: [01-notifications-foundation.md](01-notifications-foundation.md) — Flyway V9 tables existed while runtime still used in-memory stores

## Change

| Item | Delivery |
|---|---|
| Preferences | `JpaNotificationPreferenceStore` upserts on unique (org, recipient, channel, event) |
| Outbox | `JpaNotificationOutboxStore` persists QUEUED/SENT_LOCAL/FAILED/SKIPPED_OPT_OUT with idempotency |
| In-memory demotion | `InMemoryNotification*Store` unit-test only (no Spring `@Component`) |
| Activation | `PaidMessagingProviderMode.DISABLED`; local capture only — not provider delivery |

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=JpaNotificationStoreIntegrationTests,NotificationDispatchServiceTests,NotificationOutboxMigrationTests test
# Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
```

## Not claimed

- Real provider onboarding / paid email/SMS/push
- Closure of #37 / #64
