# OPS-01 operator remote-command UI

Dated 2026-12-01 (Asia/Colombo). Technical UI slice for [#23](https://github.com/Suthankan1/voltgrid/issues/23) / master [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Station detail **Remote operations** section with capability-gated start/stop forms.
2. Operator BFF mutations `requestStartTransaction` / `requestStopTransaction` via Station GraphQL.
3. UI policy fail-closed for offline stations, missing/unknown `supportedCommandsJson`, and non-fresh / non-definitive availability.
4. Live payment / partner / OCPI / CommercialActivationGate remain DISABLED and unwired.

## Evidence

```bash
cd apps/operator-web
node --test tests/remote-command-policy.test.mjs tests/station-detail-model.test.mjs tests/station-detail-components.test.mjs
# Residual browser journey (requires local OIDC fixture / CI):
# pnpm test:e2e -- e2e/remote-command-journey.spec.ts
```

Extended unlock/reset/ChangeAvailability/firmware remain explicitly DISABLED in the
Remote operations UI. See also
[vg-residual/05-frontend-journeys-landed-surfaces.md](../vg-residual/05-frontend-journeys-landed-surfaces.md).

## Not claimed

- Physical charger acceptance or live dispatch on hardware
- Unlock / reset / ChangeAvailability / firmware enablement
- Closure of #23 / #64
- Commercial activation
