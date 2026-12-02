# DRV-01 / DRV-06 driver PWA Next.js chrome

Dated 2026-12-02 (Asia/Colombo). Frontend residual for [#30](https://github.com/Suthankan1/voltgrid/issues/30) / [#33](https://github.com/Suthankan1/voltgrid/issues/33) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Next.js App Router chrome under `apps/driver-web` with installable routes: `/discover`, `/qr`, `/session`, `/history`, `/support`, `/payment` (disabled).
2. Mobile shell + primary tab nav from landed `DRIVER_NAV_ITEMS`.
3. Fail-closed discover/session banners via `driverShellStatus` helper.
4. History page wires `driverChargingHistory` fetch + `interpretDriverHistoryPage` (export DISABLED; paid-invoice claims withheld).
5. Focused unit tests for chrome presentation models.

## Evidence

```bash
cd apps/driver-web
node --test tests/driver-chrome-model.test.mjs tests/driver-shell-foundation.test.mjs tests/driver-history-policy.test.mjs
# pass
```

## Not claimed

- Full OIDC / Keycloak sign-in for driver PWA
- Live remote start/stop, licensed map tiles, licensed payment capture
- Camera QR scanner hardware path
- Closure of #30 / #33 / #64
- Partner/OCPI/CommercialActivationGate enablement
