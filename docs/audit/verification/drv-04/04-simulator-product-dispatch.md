# DRV-04 — SIMULATOR product dispatch path

Dated 2026-12-02 (Asia/Colombo). Product integration residual for [#31](https://github.com/Suthankan1/voltgrid/issues/31) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires the landed evaluate-and-deny surface onto a **SIMULATOR-only** OPS-01 durable dispatch path. Production default remains `LiveHardwareDispatchMode.DISABLED` (`DISPATCH_MODE` constant + `voltgrid.driver.live-hardware-dispatch-mode` default). There is **no physical LIVE** hardware value. Payments, partner/OCPI, PnC, V2G, and `CommercialActivationGate` stay unwired / DISABLED.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `03885056` (post `#382` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Production default DISABLED | `DriverRemoteCommandService.DISPATCH_MODE` | Unit + Mac gate |
| SIMULATOR start/stop → `ACCEPTED_FOR_DISPATCH` | `RemoteStationCommandService` enqueue | `DriverRemoteCommandServiceTests` |
| Eligible DISABLED still denies | `DENIED_LIVE_HARDWARE_DISABLED`, no CALL | Unit tests |
| Negative matrix unchanged | invalid/ownership/idempotency/capability/freshness/availability/session | Unit tests |
| Driver client | `driver-command-api.ts` + policy SIMULATOR observe | Node tests |
| Live feature gate | `liveRemoteStartStop: false` | Feature gates + Mac gate |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=DriverRemoteCommandServiceTests test

cd ../../apps/driver-web
node --test tests/driver-command-policy.test.mjs

python3 tests/infrastructure/verify-drv-04-remote-start-contract.py
```

## Coordination

- Does **not** close #31 / #64.
- Does **not** enable physical LIVE hardware, licensed payments, partner/OCPI, PnC, or V2G.
- Native OCPP WebSocket simulator ITs continue to exercise OPS-01/`StationCommandService` directly; this slice proves the **driver product path** can reach that same durable entry under SIMULATOR.

## Not claimed

- Full #31 acceptance (payment/quote prerequisites, full UI journey, native-language review)
- Physical charger activation or pilot LIVE mode
- CommercialActivationGate wiring
