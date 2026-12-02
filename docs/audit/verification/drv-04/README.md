# DRV-04 Verification

Verification evidence for **DRV-04: Driver remote start/stop** ([Issue #31](https://github.com/Suthankan1/voltgrid/issues/31)).

## Reports

- [01-remote-start-stop-foundation.md](01-remote-start-stop-foundation.md) — Gated driver command evaluation; live hardware dispatch DISABLED.
- [02-driver-command-graphql-surface.md](02-driver-command-graphql-surface.md) — Station GraphQL driver-path mutations + driver-web fail-closed decision interpretation.
- [03-remote-start-tip-regression.md](03-remote-start-tip-regression.md) — Tip re-verification + Mac static fail-closed / no-live-commands gate (Refs #64).
- [04-simulator-product-dispatch.md](04-simulator-product-dispatch.md) — SIMULATOR-only product path onto OPS-01 durable dispatch; production DISABLED; no physical LIVE.
- [05-driver-simulator-command-chrome.md](05-driver-simulator-command-chrome.md) — Driver `/session` evaluate chrome; SIMULATOR observe only; live gates stay DISABLED.
