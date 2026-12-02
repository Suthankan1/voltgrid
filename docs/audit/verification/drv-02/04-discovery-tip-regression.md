# DRV-02 — discovery tip regression (map tiles DISABLED)

Dated 2026-12-02 (Asia/Colombo). Refs [#29](https://github.com/Suthankan1/voltgrid/issues/29) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #29).

Original cells [01-…](01-discovery-api-foundation.md), [02-…](02-discovery-graphql-surface.md). Re-verifies viewport-bounded list discovery on tip with **gates DISABLED**: `MapProviderMode.DISABLED`, STALE/UNKNOWN never definitive free capacity, no invented coordinates. `CommercialActivationGate` unwired.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `57cc3133a72c9a0e5d6d894c2ac725e3846fcd53` (`57cc3133` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Map provider hard-DISABLED | `StationDiscoveryQueryService.MAP_PROVIDER_MODE` | Unit + static gate |
| GraphQL page mode | `discoverSites` → `mapProviderMode` | Controller + static |
| Driver policy | `mayRenderLicensedMapTiles` false | Node test |
| No invented capacity | STALE/UNKNOWN non-definitive | Service tests |

## Automated evidence

```bash
python3 tests/infrastructure/verify-drv-02-discovery-contract.py

cd services/station-service
./mvnw -Dtest=StationDiscoveryQueryServiceTests,StationDiscoveryCatalogServiceTests test

cd apps/driver-web
node --test tests/discovery-list-policy.test.mjs
```

## Coordination

- Follows open `#387` DRV-01; avoids Worker B/C lanes and other open residuals.

## Explicit non-claims

- Licensed map tiles / geocoder / directions
- Closure of #29 / #64
- `CommercialActivationGate` (remains unwired; gates DISABLED)
