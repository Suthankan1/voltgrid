# ADM-03 — Complaint support status UI wire

Dated 2026-12-02 (Asia/Colombo). Frontend residual over landed GraphQL
`complaintSupportStatus`. Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

## Scope

1. Operator BFF query for `complaintSupportStatus`.
2. Fail-closed interpretation — messaging and SLA timers never enable in UI.
3. Admin page `/admin/complaints`.

Counsel-approved SLA calendars stay DISABLED.

## Evidence

```bash
cd apps/operator-web
node --test tests/complaint-support-policy.test.mjs
```

## Not claimed

- Trilingual driver UI / agent queue / guest intake
- Counsel-approved SLA calendar or live messaging
- Closure of #36 / #64
