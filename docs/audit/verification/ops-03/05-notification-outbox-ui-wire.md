# OPS-03 — Notification outbox UI wire

Dated 2026-12-02 (Asia/Colombo). Frontend residual over landed GraphQL
`notificationProviderStatus` / `notificationOutbox` on tip after #431.
Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

## Scope

1. Operator BFF query for provider status + redacted outbox.
2. Fail-closed interpretation — paid providers / remote delivery never enable UI claims.
3. Admin page `/admin/notifications` with unavailable ≠ empty semantics (no invented org id).

Paid messaging stays DISABLED. CommercialActivationGate unwired.

## Evidence

```bash
cd apps/operator-web
node --test tests/notification-outbox-policy.test.mjs
```

## Not claimed

- Real provider onboarding / paid email/SMS/push
- Closure of #37 / #64
