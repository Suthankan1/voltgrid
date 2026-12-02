# VG-204 — Dispatch defer when peer holds OCPP session

Dated 2026-12-02 (Asia/Colombo). Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #6). Command lifecycle lineage also Refs [#10](https://github.com/Suthankan1/voltgrid/issues/10) (do not reopen).

Closes the **software** half of VG-201/08 “shared WS session registry” that fencing did not cover for dispatch: `OcppWebSocketHandler.activeSessionMap` is process-local. A replica that claims a dispatch while the live socket lives on a peer must **not** complete the command as `UNCERTAIN`.

## Change

| Item | Delivery |
|---|---|
| Peer defer | `sendCall == false` + no local session + station `ONLINE` with `connectionGeneration > 0` → `recordRetry(..., "no_local_session")` |
| Local ambiguous | Local session present or no active generation → keep `UNCERTAIN` (existing fail-closed) |
| Evidence | `StationCommandDispatchRecoveryIntegrationTests.defersUncertainWhenPeerHoldsActiveSessionGeneration` |

## Tests

```bash
cd services/station-service
./mvnw -Dtest=StationCommandDispatchRecoveryIntegrationTests test
```

## Not claimed

- Shared Redis/DB session registry (still process-local map)
- Exactly-once wire delivery
- Dual-context live WebSocket drain matrix (optional follow-up)
- Closure of #6 / #10 / #64
