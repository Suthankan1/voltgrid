# DRV-04 — remote start tip regression (fail-closed)

Dated 2026-12-02 (Asia/Colombo). Refs [#31](https://github.com/Suthankan1/voltgrid/issues/31) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #31).

Original cells [01-…](01-remote-start-stop-foundation.md) and [02-…](02-driver-command-graphql-surface.md). Re-verifies driver remote start/stop stays **fail-closed** on tip: `LiveHardwareDispatchMode.DISABLED`, **no live commands** (`dispatched=false`; no OCPP outbox / WebSocket CALL), driver-web refuses suspicious LIVE/ACCEPTED payloads. `CommercialActivationGate` unwired.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `d3c11be8bb934d2fa8637d1d7f035dd0f9a504ff` (`d3c11be8` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Dispatch mode hard-DISABLED | `DriverRemoteCommandService.DISPATCH_MODE` | `DriverRemoteCommandServiceTests` |
| Eligible start/stop still DENIED_LIVE_HARDWARE_DISABLED | Service evaluation | Unit tests + static gate |
| GraphQL mutations never claim live dispatch | `driverRequestStartTransaction` / Stop | schema comments + controller |
| `dispatched()` requires ACCEPTED + commandId | `DriverCommandDecision` | Static gate |
| Driver-web fail-closed interpretation | `interpretDriverCommandDecision` | `driver-command-policy.test.mjs` |
| Feature gate liveRemoteStartStop false | `DriverFeatureGates` | Static gate |

## Automated evidence

```bash
python3 tests/infrastructure/verify-drv-04-remote-start-contract.py

cd services/station-service
./mvnw -Dtest=DriverRemoteCommandServiceTests test

cd apps/driver-web
node --test tests/driver-command-policy.test.mjs
```

## Coordination

- Avoids open `#308` `#316` `#319` `#321` `#322` `#324` `#327` `#334` `#335` `#337`–`#343` `#346`–`#349`.
- Avoids Worker B ADM-03 / HOST-01 / PAY-01 and Worker C FLT-01 / DRV-10 / AUTH-01.
- Does not enable live hardware, payments, map tiles, or partner bridges.

## Explicit non-claims

- Live hardware / simulator-backed driver start/stop in product path
- Dedicated DRIVER OIDC role
- Closure of #31 / #64
- `CommercialActivationGate` (remains unwired; gates DISABLED)
