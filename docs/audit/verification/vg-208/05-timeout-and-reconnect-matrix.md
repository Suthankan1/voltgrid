# VG-208 Timeout and reconnect matrix

- **Issue**: [#10](https://github.com/Suthankan1/voltgrid/issues/10)
- **Branch**: `remediation/vg-208-timeout-reconnect`
- **Base**: `5553cc102d94fb0bb0af42186d496f10a9609cd6`

## Behaviour

- Expired `REQUESTED` and `PENDING` commands become `TIMED_OUT`.
- A timeout is not recorded as a charger rejection.
- Late `CALL_RESULT` after `TIMED_OUT` is ignored.
- Expired `REQUESTED` commands abandon their sealed dispatch row so a later reconnect cannot send them.
- Disconnect leaves unpublished `REQUESTED` commands recoverable; reconnect recovers them before timeout.
- Process-restart style recovery continues to use `StationCommandDispatchRelay.recoverNext()`.

`StationCommandTimeoutScheduler` polls when `voltgrid.station.command-timeout.enabled=true`.

## Tests

PostgreSQL 18.6 via Testcontainers. No physical charger.

| Case | Test | Result |
|---|---|---|
| Pending timeout, late Accepted ignored | `timesOutPendingCommandsWithoutRecordingAChargerRejection` | passed |
| Requested timeout abandons outbox | `abandonsExpiredRequestedDispatchSoReconnectDoesNotSend` | passed |
| Reconnect before timeout | `recoversRequestedCommandWhenStationReconnectsBeforeTimeout` | passed |
| Process restart recovery | `processRestartRecoversUnpublishedRequestedCommand` | passed |

## Not claimed

- Independent OCPP simulator and physical hardware.
- Stopping PostgreSQL mid-recovery.
- Issue #10 remains open.
