# DRV-01 Verification

Verification evidence for **DRV-01: Driver PWA/mobile experience** ([Issue #30](https://github.com/Suthankan1/voltgrid/issues/30)).

## Reports

- [01-driver-pwa-shell-foundation.md](01-driver-pwa-shell-foundation.md) — Route shell, feature gates, installable manifest, offline cache policy; live charging/payments disabled.
- [02-driver-shell-status-ui-wire.md](02-driver-shell-status-ui-wire.md) — Fail-closed `driverShellStatus` GraphQL wire + journey `shell` step (Refs #64).
- [03-driver-shell-graphql-surface.md](03-driver-shell-graphql-surface.md) — GraphQL `driverShellStatus`; live start/stop, payment, map tiles DISABLED.
- [04-driver-shell-tip-regression.md](04-driver-shell-tip-regression.md) — Tip re-verification Mac gate (Refs #64).
- [05-driver-pwa-next-chrome.md](05-driver-pwa-next-chrome.md) — Next.js App Router discover/history/session chrome; live gates stay DISABLED.
- [06-driver-oidc-signin-chrome.md](06-driver-oidc-signin-chrome.md) — Fail-closed OIDC BFF + `/sign-in` chrome; auth gates on session/history/payment.
