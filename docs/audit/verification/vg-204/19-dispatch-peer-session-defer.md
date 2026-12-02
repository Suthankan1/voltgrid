# VG-204 — Dispatch defer when peer holds OCPP session

Dated 2026-12-02 (Asia/Colombo). Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

Closes the **software** half of VG-201/08 “shared WS session registry” that fencing did not cover for dispatch: `OcppWebSocketHandler.activeSessionMap` is process-local. A replica that claims a dispatch while the live socket lives on a peer must **not** complete the command as `UNCERTAIN`.

## Change

| Item | Delivery |
|---|---|
| Peer defer | `sendCall == false` + no local session + station `ONLINE` with `connectionGeneration > 0` → `recordRetry(..., "no_local_session")` |
| Local ambiguous | Local session present or no active generation → keep `UNCERTAIN` (existing fail-closed) |
| Single-context evidence | `StationCommandDispatchRecoveryIntegrationTests.defersUncertainWhenPeerHoldsActiveSessionGeneration` |
| Dual-context evidence | `DualContextStationCommandDispatchPeerSessionIntegrationTests.replicaWithoutLocalSessionDefersAndPeerHandlerDrainsPending` — distinct real `OcppWebSocketHandler`s; WS only on B; A defers; B `recoverNext` → `PENDING` |

## Tests

```bash
cd services/station-service
./mvnw -Dtest=StationCommandDispatchRecoveryIntegrationTests,DualContextStationCommandDispatchPeerSessionIntegrationTests test
```

## Not claimed

- Shared Redis/DB session registry (still process-local map)
- Exactly-once wire delivery
- Closure of #6 / #10 / #64
