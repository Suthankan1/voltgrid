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

## December 2026 scheduled recovery

The release-candidate run observed one scheduler making two failed retries of the same command in 13 milliseconds as its peer was shutting down. The three-attempt limit then left the command in `UNCERTAIN` before the surviving peer could send it. [Station integration job](https://github.com/Suthankan1/voltgrid/actions/runs/46943175664/job/143683471630)

Station migration V66 adds a nullable timestamp for the next scheduled attempt. PostgreSQL sets the deadline under the row lock and checks it when either scheduler polls. The first failure defers scheduled retries for one second and the second for two seconds. Other eligible rows can still be claimed. A reconnect or explicit recovery can retry immediately with the same message ID and authorization checks. Three failed attempts still exhaust the budget.

Apply V66 before starting updated Station instances. Existing dispatches are eligible immediately. Older schedulers ignore the timestamp, so all scheduler replicas must be updated for the delay to hold across the deployment. Rolling back the application can leave the additive column in place.
