# DRV-01 driver OIDC sign-in chrome

Dated 2026-12-02 (Asia/Colombo). Frontend residual for [#30](https://github.com/Suthankan1/voltgrid/issues/30) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Driver PWA BFF OIDC routes: `/api/auth/login`, `/api/auth/callback`, `/api/auth/logout`, `/api/auth/session`.
2. `/sign-in` chrome with fail-closed states: ready / unavailable / signed-in.
3. Auth gates on `/session`, `/history`, `/payment` when anonymous.
4. Opaque httpOnly session cookies (`voltgrid_driver_session`); tokens never leave the server.
5. Missing OIDC env does **not** crash the PWA shell — sign-in returns unavailable / 503.

## Evidence

```bash
cd apps/driver-web
node --test tests/driver-auth-chrome.test.mjs tests/oidc-startup.test.mjs tests/driver-chrome-model.test.mjs
# pass
```

## Not claimed

- Production Keycloak realm cutover / live e2e against hosted IdP
- Live remote start/stop, licensed payment capture, licensed map tiles
- Operator org-switcher UX for drivers
- Closure of #30 / #64
- Partner/OCPI/CommercialActivationGate enablement
