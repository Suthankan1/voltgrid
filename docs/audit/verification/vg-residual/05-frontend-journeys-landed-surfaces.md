# Frontend journeys residual (operator + driver)

Dated 2026-12-02 (Asia/Colombo). Residual slice for
[#64](https://github.com/Suthankan1/voltgrid/issues/64) item 4 from
[02-locally-verifiable-acceptance-inventory-2026-12-02.md](02-locally-verifiable-acceptance-inventory-2026-12-02.md).

Does **not** edit `station.graphqls`, touch OPS-01 GraphQL PR #295, enable live
hardware, licensed payments, map tiles, or `CommercialActivationGate`.

## Scope

1. **Operator-web (OPS-01)** — Remote operations journey evidence over landed UI:
   offline withhold, unknown capability deny, gated start/stop when verified,
   extended unlock/reset/firmware explicitly DISABLED in UI.
2. **Driver-web (DRV-01/02/04/05/06)** — Discovery list presentation policy +
   composed discover→payment journey that keeps live gates fail-closed even when
   GraphQL payloads claim ENABLED/LIVE/SETTLED.
3. **Tip companion** — connectivity/offline composition + Mac static gate:
   [07-frontend-fail-closed-journey-tip-regression.md](07-frontend-fail-closed-journey-tip-regression.md).

## Evidence

```bash
cd apps/operator-web
node --test tests/remote-command-policy.test.mjs tests/station-detail-model.test.mjs tests/station-detail-components.test.mjs
# Playwright (CI / local OIDC fixture):
# pnpm test:e2e -- e2e/remote-command-journey.spec.ts

cd apps/driver-web
node --test tests/discovery-list-policy.test.mjs tests/driver-journey-composition.test.mjs tests/driver-command-policy.test.mjs tests/driver-history-policy.test.mjs tests/live-session-policy.test.mjs
```

## Not claimed

- Closure of #23 / #29 / #64 or VG-202–209 issues
- Live charger dispatch on physical hardware
- Licensed map tiles / payment capture / history export enablement
- Wiring `remoteCommandCapabilityStatus` from open #295
- Full Next.js driver PWA chrome (shell foundation + policy journeys only)
