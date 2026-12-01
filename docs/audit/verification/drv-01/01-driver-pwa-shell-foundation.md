# DRV-01 driver PWA shell foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#30](https://github.com/Suthankan1/voltgrid/issues/30).

## Scope

1. New `apps/driver-web` shell package with mobile-first route registry (discover, charger, QR, quote, session, history, support, payment, sign-in).
2. Feature gates: live remote start/stop, licensed payment capture, map tiles, sensitive financial offline cache all **false**.
3. Installable `manifest.webmanifest` (`start_url=/discover`, `display=standalone`).
4. Offline policy: shell/discovery metadata may cache; financial data must not; offline availability claims forbidden.

Payments/licensed gateway and live charger commands stay disabled. Native translation review remains external. No Next.js UI journey claimed yet.

## Evidence

```bash
cd apps/driver-web
node --test tests/driver-shell-foundation.test.mjs
# 4/4 pass
```

## Not claimed

- Full Next.js driver UI / OIDC driver identity
- Live start/stop, payment capture, or map tiles
- Closure of #30
