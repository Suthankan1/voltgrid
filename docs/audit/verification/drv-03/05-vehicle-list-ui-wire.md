# DRV-03 — vehicle list UI wire

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#40](https://github.com/Suthankan1/voltgrid/issues/40) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `driverVehicles` + `vehicleCatalogueStatus` into driver-web `/vehicles`. Catalogue stays **UNVERIFIED_ONLY**. Charge curve and arrival range claims stay **false**. Missing connector/power metadata stays UNKNOWN — never invented.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `64250c9e` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getDriverVehicles` | Node API test |
| Fail-closed chrome | `buildVehiclesChromeModel` | Chrome model test |
| `/vehicles` surface | list + gate copy | Page wire |
| Catalogue gate | UNVERIFIED_ONLY | Policy + API refuse |

## Automated evidence

```bash
cd apps/driver-web
node --test tests/driver-vehicle-api.test.mjs tests/vehicle-compatibility-policy.test.mjs tests/driver-chrome-model.test.mjs

python3 tests/infrastructure/verify-drv-03-vehicle-profile-contract.py
```

## Not claimed

- Full #40 closure
- Verified catalogue promotion / license review
- Guaranteed charge speed or arrival range
- Create/set-default/delete vehicle mutations in PWA chrome
