# VG-208 — OCPP WebSocket simulator acceptance

- **Issue**: [#10](https://github.com/Suthankan1/voltgrid/issues/10)
- **Branch**: `remediation/vg-208-ocpp-websocket-simulator`
- **Preserves**: #111 dispatch claim / UNCERTAIN / generation fencing and prior lifecycle tests

## Capability

`OcppWebSocketSimulatorIntegrationTests` connects a real WebSocket client with subprotocol `ocpp2.0.1` to the running Station Service (`/ocpp/{stationId}`) and verifies:

- `RequestStartTransaction` CALL delivery over the live socket
- Accepted CALLRESULT → `ACCEPTED`
- Duplicate CALLRESULT remains idempotent
- `RequestStopTransaction` CALL + Rejected CALLRESULT → `REJECTED`
- Unknown messageId CALLRESULT does not close the session

This is not a fake `OcppCommandSender` stub. Physical hardware acceptance remains explicitly blocked.

## Tests

| Test | Result |
| --- | --- |
| `OcppWebSocketSimulatorIntegrationTests.requestStartAndStopOverRealWebSocketIncludingRejectAndDuplicateResult` | Pass |

## Not claimed

- Multi-process relay ownership under concurrent JVMs.
- Crash/restart recovery beyond existing #111 coverage.
- Physical charger acceptance.
- Closure of #10.
