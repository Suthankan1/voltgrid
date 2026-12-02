# DRV-08 driver reservations UI

Dated 2026-12-02 (Asia/Colombo). Frontend residual for [#52](https://github.com/Suthankan1/voltgrid/issues/52) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Driver PWA `/reservations` chrome over landed Station GraphQL `reservationGateStatus` + `driverReservations`.
2. Fail-closed: charger-confirmed claims stay DISABLED; payment capture stays DISABLED.
3. Empty / unavailable / live list states; secondary shell link (not a primary tab).
4. No create/cancel mutation chrome in this slice.

## Evidence

```bash
cd apps/driver-web
node --test tests/reservation-chrome.test.mjs tests/reservation-policy.test.mjs tests/driver-shell-foundation.test.mjs
# pass
```

## Not claimed

- Request/cancel reservation mutation chrome
- Charger-confirmed / OCPI reservation promotion
- Live booking notifications
- Closure of #52 / #64
- Partner/OCPI/CommercialActivationGate enablement
