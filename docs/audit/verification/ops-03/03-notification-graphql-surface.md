# OPS-03 notification GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#37](https://github.com/Suthankan1/voltgrid/issues/37) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Queries `notificationProviderStatus` and `notificationOutbox`.
2. Mutations `upsertNotificationPreference` and `dispatchNotification`.
3. `PaidMessagingProviderMode` stays DISABLED; `remoteDeliveryClaimed` always false; `SENT_LOCAL` is sandbox capture only.
4. Payload redaction remains server-side; tenant-scoped via active organization context.

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=NotificationDispatchServiceTests,NotificationGraphQlControllerTests,OperationalTicketGraphQlControllerTests test
# BUILD SUCCESS
```

## Not claimed

- Real provider onboarding / paid email/SMS/push
- Closure of #37 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement

Tip regression: [04-notifications-tip-regression.md](04-notifications-tip-regression.md).
