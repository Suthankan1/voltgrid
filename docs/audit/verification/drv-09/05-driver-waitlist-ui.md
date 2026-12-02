# DRV-09 driver waitlist UI

Dated 2026-12-02 (Asia/Colombo). Frontend residual for [#56](https://github.com/Suthankan1/voltgrid/issues/56) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Driver PWA `/waitlist` chrome over landed Station GraphQL `waitlistStatus` (+ optional `stationWaitlist` when EVSE env is set).
2. Fail-closed: guaranteed start stays DISABLED; ETA always uncertain.
3. Distinct from DRV-08 reservations; no join/cancel mutation chrome in this slice.
4. Secondary shell link (not a primary tab).

## Evidence

```bash
cd apps/driver-web
node --test tests/waitlist-chrome.test.mjs tests/waitlist-policy.test.mjs tests/driver-shell-foundation.test.mjs
# pass
```

## Not claimed

- Join/cancel waitlist mutation chrome
- Guaranteed start-time claims
- Notification dispatch UI
- Closure of #56 / #64
- Partner/OCPI/CommercialActivationGate enablement
