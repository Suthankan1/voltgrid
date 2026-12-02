# DRV-11 driver accessibility discovery UI

Dated 2026-12-02 (Asia/Colombo). Frontend residual for [#54](https://github.com/Suthankan1/voltgrid/issues/54) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Driver PWA `/accessibility` chrome over landed Station GraphQL `accessibilitySurveyStatus` + `verifiedWheelchairAccessibleSites`.
2. Fail-closed: inference stays DISABLED; UNKNOWN never treated as VERIFIED_NO / inaccessible.
3. Secondary shell link (not a primary tab); no survey-recording mutation chrome in this slice.
4. Distinct from generic `/discover` list — verified wheelchair filter only.

## Evidence

```bash
cd apps/driver-web
node --test tests/accessibility-survey-chrome.test.mjs tests/accessibility-discovery-policy.test.mjs tests/driver-shell-foundation.test.mjs
# pass
```

## Not claimed

- Photo/charger-type inference enablement
- Survey recording mutation chrome
- Closure of #54 / #64
- Partner/OCPI/CommercialActivationGate enablement
