# CORE-02 — operator site geospatial UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#19](https://github.com/Suthankan1/voltgrid/issues/19) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `sites` geospatial fields into operator `/admin/site-geospatial` chrome and surfaces fail-closed map-tile gates from `driverShellStatus.licensedMapTiles`. licensed map tiles stay DISABLED; CommercialActivationGate stays unwired; unknown coordinates remain unknown.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `2fbac0b0` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Policy gates | `interpretGeospatialGate` / `mayRenderLicensedMapTiles` | Policy test |
| Coordinate pairs | `validateCoordinatePair` | Policy test |
| Site inventory | `buildGeospatialModel` + GeospatialView | Model + component tests |
| Admin chrome | `/admin/site-geospatial` + ADMIN_NAV | Auth/admin route test |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/geospatial-policy.test.mjs tests/geospatial-model.test.mjs tests/geospatial-components.test.mjs tests/auth-and-admin.test.mjs
pnpm exec tsc --noEmit

python3 tests/infrastructure/verify-core-02-geospatial-contract.py
```

## Not claimed

- Full #19 / #64 closure
- Licensed map provider / tile productization
- Fabricated seed coordinates
- Wiring CommercialActivationGate
