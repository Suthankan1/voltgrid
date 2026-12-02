# DRV-06 driver history page chrome

Dated 2026-12-02 (Asia/Colombo). PWA history route over landed GraphQL for [#33](https://github.com/Suthankan1/voltgrid/issues/33) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. `/history` App Router page in `apps/driver-web`.
2. `getDriverChargingHistory` Station GraphQL helper.
3. Presentation refuses export enablement and paid-invoice claims while capture gate is off.
4. Empty vs unavailable vs live states without inventing totals.

## Evidence

```bash
cd apps/driver-web
node --test tests/driver-chrome-model.test.mjs tests/driver-history-policy.test.mjs
```

## Not claimed

- Privacy-approved export enablement
- Closure of #33 / #64
- Any live payment / partner enablement
