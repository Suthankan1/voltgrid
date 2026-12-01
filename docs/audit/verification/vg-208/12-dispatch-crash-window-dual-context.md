# VG-208 — Dispatch crash-window dual-context

- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only
- **Closes residual from** [06-dispatch-claim-boundary.md](06-dispatch-claim-boundary.md): crash between command-state and dispatch-row updates across processes

## Change

`StationCommandDispatchRelay.complete` and exhausted `recordRetry` now update command status and abandon/publish the dispatch row in a **single** `REQUIRES_NEW` transaction. A process crash can no longer leave `PENDING`/`REJECTED`/`UNCERTAIN` with a still-claimable unpublished dispatch row.

## Dual-context evidence

`DualContextStationCommandDispatchCrashWindowIntegrationTests` boots two independent Spring contexts sharing Postgres:

| Cell | Assertion | Status |
| --- | --- | --- |
| Happy path atomic visibility | Peer never sees `PENDING` with `published_at IS NULL` | PASSED |
| Historical orphan cleanup | Expired claim + non-`REQUESTED` command → peer abandons without wire send | PASSED |

```bash
cd services/station-service
./mvnw -Dtest=DualContextStationCommandDispatchCrashWindowIntegrationTests,StationCommandDispatchRecoveryIntegrationTests test
```

## Not claimed

- Multi-process continuous ownership competition under sustained load (separate slice).
- Exactly-once wire delivery (at-least-once remains).
- Closure of #10 / #64.
