# DRV-03 driver vehicle profile UI

Dated 2026-12-02 (Asia/Colombo). Frontend residual for [#40](https://github.com/Suthankan1/voltgrid/issues/40) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Driver PWA `/vehicles` chrome over landed Station GraphQL `driverVehicles` + `vehicleCatalogueStatus`.
2. Fail-closed presentation: `UNVERIFIED_ONLY`; verified catalogue promotion and charge/range claims stay DISABLED even if the server echoes true flags.
3. Empty vs unavailable vs live list states; secondary shell link (not primary tab).
4. Focused unit tests for profile policy + chrome model.

## Evidence

```bash
cd apps/driver-web
node --test tests/vehicle-profile-policy.test.mjs tests/vehicle-compatibility-policy.test.mjs tests/driver-shell-foundation.test.mjs
# pass
```

## Not claimed

- Create / set-default / soft-delete mutation chrome
- Verified catalogue onboarding / license review
- Guaranteed charge speed or arrival range
- Live EVSE compatibility evaluator UI
- Closure of #40 / #64
- Partner/OCPI/CommercialActivationGate enablement
