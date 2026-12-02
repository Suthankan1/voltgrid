# VG-208 — Live OCPP simulator timeout / UNCERTAIN matrix

- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10) only (do not reopen)
- **Base**: main `0d293ee`
- **Complements**: #122 accepted/rejected/duplicate simulator; fixture `StationCommandTimeoutReconnectIntegrationTests`

## Coverage

| Cell | Evidence | Status |
| --- | --- | --- |
| PENDING over live WS → expire → `TIMED_OUT` | `pendingCommandTimesOutOverLiveWebSocketAndIgnoresLateAccepted` | PASSED |
| Late Accepted after `TIMED_OUT` ignored | same | PASSED |
| Socket close while PENDING → `UNCERTAIN` | `disconnectMarksPendingCommandUncertainOverLiveWebSocket` | PASSED |
| Late Accepted after `UNCERTAIN` ignored post-reconnect | same | PASSED |
| REQUESTED expiry abandon / reconnect recover / expire-during-auth | [22-…](22-simulator-timeout-reconnect-requested-matrix.md) | PASSED (residual) |

```bash
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorTimeoutReconnectIntegrationTests test
# Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
```

## Not claimed

- Auth reject/revoke on live WS (see dossier 10 / 20), meter RFC3339 on live WS, multi-process crash/relay, physical hardware.
- Closure of #10.
