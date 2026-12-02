# VG-204 — Generation-check → frame-process TOCTOU fail-closed

Dated 2026-12-02 (Asia/Colombo). Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #6).

Residual from `03-station-disconnect-fence.md` / after `05-dual-context-connection-fencing.md`: the WebSocket handler could pass `isGenerationActive`, then a peer reconnect could bump `connection_generation` before durable frame mutations ran.

## Change

| Item | Delivery |
|---|---|
| Connectivity | Generation-gated `recordActivity` / `markOnline` throw `SupersededConnectionGenerationException` without mutating |
| Processor | WS path passes session generation into `process(...)`; Heartbeat/Boot/Status/Authorize/Tx/MeterValues use gated writes |
| Handler | Catches superseded → `POLICY_VIOLATION`; test hook injects peer reconnect into the window |
| Evidence | Dual-context IT + unit tests |

## Tests

```bash
cd services/station-service
./mvnw -Dtest=DualContextStationConnectionFencingIntegrationTests,StationConnectivityServiceTests,OcppWebSocketHandlerTests test
```

## Not claimed

- Holding a row lock across the entire OCPP process (including remote Authorize)
- Connector-row mutation atomicity in the same TX as the generation claim beyond the pre-update activity gate
- Closure of #6 / #64
- Freeze attestation
