# VG-208 — Live WS PENDING late Accepted residual

- **Refs**: [#64](https://github.com/Suthankan1/voltgrid/issues/64), [#10](https://github.com/Suthankan1/voltgrid/issues/10) only (non-closing; do not reopen #10)
- **Main tip at evidence**: `4bd9e310` (`4bd9e31067271fe6bfb47681f09183780e2cef5b`) — post `#335`/`#348`
- **When**: 2026-12-02 10:47 Asia/Colombo
- **Companion to**: [08-…](08-simulator-timeout-reconnect-matrix.md) / [22-…](22-simulator-timeout-reconnect-requested-matrix.md) late-Accepted-after-terminal cells; `#314` auth-revoke late Accepted

Closes the **PENDING-path** late Accepted residual: Accepted while PENDING becomes `ACCEPTED` without observation; duplicate late Accepted and late CALL_ERROR after `ACCEPTED` are ignored; stale Accepted for a prior `TIMED_OUT` command does not disturb a new `PENDING` command.

## Cells

| Cell | Result |
| --- | --- |
| PENDING → Accepted → `ACCEPTED`, `observedAt` null (Accepted ≠ charging) | **Pass** |
| Duplicate late Accepted after `ACCEPTED` ignored (tx id unchanged) | **Pass** |
| Late CALL_ERROR after `ACCEPTED` ignored | **Pass** |
| Stale Accepted for prior `TIMED_OUT` does not disturb new PENDING; live Accepted still applies | **Pass** |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorPendingLateAcceptedIntegrationTests test
# Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
```

Class: `com.voltgrid.station.api.ocpp.OcppWebSocketSimulatorPendingLateAcceptedIntegrationTests`

## Not claimed

- Physical / RFID-on-hardware acceptance
- Exactly-once wire delivery
- Closure of #10 / #64
- Worker B restore-replay / ADM foundation / Worker C IaC / historical ownership
