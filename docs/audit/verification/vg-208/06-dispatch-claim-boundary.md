# VG-208 Dispatch claim and delivery boundary

- **Issue**: [#10](https://github.com/Suthankan1/voltgrid/issues/10)
- **Branch**: `remediation/vg-208-dispatch-claim-boundary`
- **Base**: `a43b2bde599030156a859d24019312ad00c05bf8`

## Changes

Before a claimed command is written to the WebSocket, `StationCommandDispatchRelay` re-checks:

- The claim owner is still current and unpublished.
- The command is still `REQUESTED`.
- The command has not expired.

A `false` send result or disconnected outcome is recorded as `UNCERTAIN`, not as a charger `Rejected` response. Exhausted retries and expiry-before-send are also uncertain. Authorization rejections remain `REJECTED`.

## Tests

Local (`./mvnw test` in `services/station-service`):

| Test | Result |
|---|---|
| `marksDisconnectedSendAsUncertainNotChargerRejection` | Pass — disconnected send → `UNCERTAIN` |
| `treatsFalseSendResultAsUncertainDelivery` | Pass — `sendCall == false` → `UNCERTAIN` |
| `doesNotTransmitAfterExpiryDuringAuthorization` | Pass — expiry during authorize → no wire send, `UNCERTAIN` |
| Full `StationCommandLifecycleIntegrationTests` | Pass |
| Full `StationCommandDispatchRecoveryIntegrationTests` | Pass |
| Full `StationCommandTimeoutReconnectIntegrationTests` | Pass |

## Session generation

`OcppWebSocketHandler.sendCall` refuses transmission when the WebSocket session generation is missing or no longer the active station generation. Combined with ambiguous-send → `UNCERTAIN`, a superseded connection cannot be reported as a charger rejection.

## Not claimed

- Physical charger acceptance.
- Exactly-once delivery.
- Crash between command-state and dispatch-row updates across separate processes.
- Concurrent multi-process relay ownership.
