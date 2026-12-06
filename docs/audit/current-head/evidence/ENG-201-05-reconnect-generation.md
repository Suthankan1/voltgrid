# ENG-201-05 — WebSocket reconnect generation ownership

**Task:** ENG-201-05 / [#574](https://github.com/Suthankan1/voltgrid/issues/574)
**Observation UTC:** 2026-12-06T05:45:00Z
**Audited main:** `92ae26d3e81b3fb4468ea0365a5b9d1817d961e6`
**Candidate tip:**  / tree 
**Classification:** VERIFY → ALREADY_VERIFIED (re-run evidence)

## Acceptance

Reproduce old-session-close-after-new-session-open; only the current connection generation may mark the station offline or accept authorized side effects.

## Source

- `OcppWebSocketHandler` — register bumps generation; closes prior local socket; close path calls `markOfflineIfGenerationMatches`.
- `StationConnectivityService.registerConnection` / generation-gated online/activity/offline (ADR 0012 fencing).

## Tests executed

| Suite | Counts |
| --- | --- |
| `DualContextStationConnectionFencingIntegrationTests` | 5/0/0 |
| `MultiInstanceStationFencingIntegrationTests` | 4/0/0 |
| `OcppWebSocketHandlerTests` | 7/0/0 |
| `StationConnectivityServiceTests` | 8/0/0 |

```sh
./mvnw -Dtest=DualContextStationConnectionFencingIntegrationTests,MultiInstanceStationFencingIntegrationTests,OcppWebSocketHandlerTests,StationConnectivityServiceTests test
```

Key cases: `staleDisconnectOnPeerContextIsFencedAfterReconnect`, peer stale frame termination, TOCTOU heartbeat without durable side effect, concurrent distinct generations, handler superseded-session close.

## Limitations

- No production hardware; Testcontainers / dual Spring contexts only.
- Ledger rows deferred (exclusive writer #1181).
