# MIC-01 — operator micromobility UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#59](https://github.com/Suthankan1/voltgrid/issues/59) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `micromobilityStatus` + `micromobilityEvseCapabilities` into operator-web `/micromobility`. Battery swap stays **DISABLED**; no passenger-car assumptions. Complements driver chrome (#433) with operator EVSE capability listing via `?stationId=&evseId=`.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `52910b50` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getMicromobilitySnapshot` | API + model tests |
| Fail-closed policy | `interpretMicromobilityStatus` | Policy test |
| `/micromobility` chrome | gate copy + capabilities via `?stationId=&evseId=` | Page + component test |
| Battery swap | always disabled / false | Policy + chrome |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/micromobility-policy.test.mjs tests/micromobility-model.test.mjs tests/micromobility-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs

python3 tests/infrastructure/verify-mic-01-micromobility-contract.py
```

## Not claimed

- Full #59 / #64 closure
- Battery swap activation
- Profile/capability mutation chrome in this slice
- Passenger-car vehicle classes
