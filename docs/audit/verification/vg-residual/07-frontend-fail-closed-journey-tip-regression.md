# Frontend fail-closed journey tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

Original cells [#301](https://github.com/Suthankan1/voltgrid/pull/301) / [05-…](05-frontend-journeys-landed-surfaces.md), [#311](https://github.com/Suthankan1/voltgrid/pull/311) driver shell wire, OPS-01 UI [02-…](../ops-01/02-operator-remote-command-ui.md), OPS-05 [01-…](../ops-05/01-offline-resilience-foundation.md). Re-verifies operator remote-ops + driver shell→payment journeys stay **fail-closed** on current `main`, and closes the **connectivity** composition gap (charger offline ≠ live remote; financial offline cache denied) without claiming hardware offline start.

Does **not** edit `station.graphqls`, wire open [#308](https://github.com/Suthankan1/voltgrid/pull/308) capability UI, enable live hardware, licensed payments/maps, or `CommercialActivationGate`.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332c874701706f3fbc3acf56cddbfbeb931` (`#315` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Driver feature gates stay false | `DriverFeatureGates` | Static gate |
| Journey includes connectivity fail-closed | `composeDriverJourney` step `connectivity` | Node tests + static gate |
| App/station offline denies live remote | `maySubmitLiveRemoteCommandWhileDisconnected` | `connectivity-resilience-policy` tests |
| Charger offline start DISABLED | `ChargerOfflineCapabilityMode.DISABLED` | OPS-05 foundation |
| Discovery map tiles DISABLED | `discovery-list-policy` | Journey + static gate |
| Suspicious LIVE GraphQL still denied | `interpretDriverCommandDecision` | Journey composition test |
| Operator offline / unknown / stale withhold | `evaluateRemoteStart` / `evaluateRemoteStop` | `remote-command-policy` tests |
| Shell status gates DISABLED | `DriverShellStatusView.current` all-false live flags | Static gate |
| CommercialActivationGate unwired | Operator remote-ops residual copy | Dossier non-claim |

## Automated evidence

```bash
python3 tests/infrastructure/verify-frontend-fail-closed-journey-contract.py

cd apps/driver-web
node --test \
  tests/driver-journey-composition.test.mjs \
  tests/connectivity-resilience-policy.test.mjs \
  tests/discovery-list-policy.test.mjs \
  tests/driver-command-policy.test.mjs \
  tests/driver-shell-status-policy.test.mjs

cd apps/operator-web
node --test tests/remote-command-policy.test.mjs tests/station-detail-model.test.mjs
```

## Coordination

- Avoids open `#308` `#315` `#316` `#319` `#321` `#322` `#324` `#326` `#327` `#334`–`#341`.
- Avoids Worker B CORE-04 `#341` and Worker C AUTH-01 / IaC / ownership lanes.
- `#339` PENDING late Accepted stays Lead-merge; this residual does not touch OCPP live-WS.

## Explicit non-claims

- Closure of #23 / #29 / #34 / #64
- Live charger dispatch, licensed map tiles, payment capture, history export
- Wiring `remoteCommandCapabilityStatus` from open #308
- Hardware local-list / charger offline authorization enablement
- `CommercialActivationGate` (remains unwired; gates DISABLED)
