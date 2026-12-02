# OPS-03 — notifications tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#37](https://github.com/Suthankan1/voltgrid/issues/37) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #37).

Original cells [01-…](01-notifications-foundation.md), [02-…](02-postgres-notification-store.md), [03-…](03-notification-graphql-surface.md). Re-verifies preference/outbox foundation, local-capture dispatch, and **gates DISABLED** (`PaidMessagingProviderMode.DISABLED`; `remoteDeliveryClaimed=false`; `SENT_LOCAL` is sandbox only). No paid provider delivery.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f9bd59be5ce7e8dc4f86c1ff125ac493` (`#341`+`#343`+`#357` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema preferences/outbox | Flyway `V9__notification_outbox_foundation.sql` | Migration tests |
| Paid providers DISABLED | `NotificationDispatchService.PAID_PROVIDER_MODE` | Unit + GraphQL |
| Local capture only | `LocalCaptureNotificationAdapter` → `SENT_LOCAL` | Dispatch tests |
| No remote delivery claim | GraphQL status/outbox views hard-code false | GraphQL tests |
| Durable stores | JPA preference/outbox on V9 | Integration tests |

## Automated evidence

```bash
python3 tests/infrastructure/verify-ops-03-notifications-contract.py

cd services/operations-service
./mvnw -Dtest=NotificationDispatchServiceTests,NotificationOutboxMigrationTests,NotificationGraphQlControllerTests,JpaNotificationStoreIntegrationTests test
```

## Coordination

- Avoids `#353`–`#357` and other open PRs (`#308`, `#319`–`#322`, `#324`, `#327`, `#334`, `#337`–`#352`, `#358`).

## Explicit non-claims

- Real provider onboarding / paid email/SMS/push
- Closure of #37 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
