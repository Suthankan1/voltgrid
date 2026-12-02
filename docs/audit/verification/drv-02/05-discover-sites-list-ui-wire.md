# DRV-02 discoverSites list UI wire

Dated 2026-12-02 (Asia/Colombo). Driver PWA list chrome over landed GraphQL for [#29](https://github.com/Suthankan1/voltgrid/issues/29) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. `getDiscoverSites` Station GraphQL helper (`discoverSites` + viewport input).
2. `/discover` page renders live/empty/unavailable list from interpreted page.
3. Fail-closed: `MapProviderMode` stays DISABLED; STALE/UNKNOWN never definitive free.
4. Default Colombo-metro query viewport is documented GraphQL input only (env overrides via `DRIVER_DISCOVERY_*`); UI does not claim map/geocoder accuracy.
5. Focused unit tests for API fail-closed + chrome list presentation.

Depends on DRV-01 App Router chrome ([drv-01/05-…](../drv-01/05-driver-pwa-next-chrome.md) / #407).

## Evidence

```bash
cd apps/driver-web
node --test tests/discovery-api.test.mjs tests/driver-chrome-model.test.mjs tests/discovery-list-policy.test.mjs
# pass
```

## Not claimed

- Licensed map tiles / geocoder / directions handoff
- Browser geolocation permission UX
- Cross-tenant public marketplace without organization scope
- Closure of #29 / #64
- Live remote start from list rows
- Partner/OCPI/payment/CommercialActivationGate enablement
