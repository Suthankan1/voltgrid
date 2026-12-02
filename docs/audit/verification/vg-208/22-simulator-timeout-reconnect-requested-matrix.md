# VG-208 — Live WS REQUESTED timeout / reconnect residual

- **Refs**: [#64](https://github.com/Suthankan1/voltgrid/issues/64), [#10](https://github.com/Suthankan1/voltgrid/issues/10) only (non-closing; do not reopen #10)
- **Main tip at evidence**: `6ab8a56f` (`6ab8a56f02443bdd507ad731bab6240d7978f8f9`) — post `#329`/`#336`
- **When**: 2026-12-02 10:35 Asia/Colombo
- **Companion to**: [08-simulator-timeout-reconnect-matrix.md](08-simulator-timeout-reconnect-matrix.md) and fixture `StationCommandTimeoutReconnectIntegrationTests`

Extends the live OCPP simulator timeout/UNCERTAIN matrix with the **REQUESTED** reconnect/abandon cells that were previously fixture-only.

## Cells

| Cell | Result |
| --- | --- |
| PENDING over live WS → expire → `TIMED_OUT`; late Accepted ignored | **Pass** (existing) |
| Socket close while PENDING → `UNCERTAIN`; late Accepted ignored post-reconnect | **Pass** (existing) |
| Expired unpublished `REQUESTED` abandoned → reconnect/recover sends **no** CALL | **Pass** (new) |
| `REQUESTED` recovers on live reconnect before timeout → `PENDING` + CALL | **Pass** (new) |
| Expiry during authorize on recover → `UNCERTAIN`, no CALL, not charger Rejected | **Pass** (new) |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorTimeoutReconnectIntegrationTests test
# Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
```

Class: `com.voltgrid.station.api.ocpp.OcppWebSocketSimulatorTimeoutReconnectIntegrationTests`

| Method | Covers |
| --- | --- |
| `pendingCommandTimesOutOverLiveWebSocketAndIgnoresLateAccepted` | PENDING → TIMED_OUT |
| `disconnectMarksPendingCommandUncertainOverLiveWebSocket` | PENDING → UNCERTAIN |
| `expiredRequestedCommandIsAbandonedSoLiveReconnectDoesNotSend` | REQUESTED expiry abandon |
| `requestedCommandRecoversOnLiveReconnectBeforeTimeout` | REQUESTED reconnect recover |
| `expiryDuringAuthorizationMarksUncertainWithoutLiveCall` | expire-during-auth → UNCERTAIN |

## Not claimed

- Physical / RFID-on-hardware acceptance
- Exactly-once wire delivery
- Closure of #10 / #64
- Worker B restore-replay / Worker C IaC / malformed `#319` / stop-observed `#316`
