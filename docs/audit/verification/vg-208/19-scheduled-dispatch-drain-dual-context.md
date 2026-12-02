# VG-208 — Dual-context scheduled dispatch drain

- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only
- **Complements**: [13-multiprocess-dispatch-ownership.md](13-multiprocess-dispatch-ownership.md) (manual `recoverNext`); mirrors VG-204 scheduled multi-instance outbox pattern for command dispatch

## Evidence

`DualContextStationCommandDispatchScheduledDrainIntegrationTests` boots two Spring contexts with `voltgrid.station.command-dispatch.recovery-enabled=true` sharing Postgres. Real `StationCommandDispatchScheduler` beans own progress (no manual `recoverNext`).

| Cell | Assertion | Status |
| --- | --- | --- |
| Independently scheduled drain | Recoverable REQUESTED → one wire send → PENDING; peer does not re-send | PASSED |

```bash
cd services/station-service
./mvnw -Dtest=DualContextStationCommandDispatchScheduledDrainIntegrationTests test
# Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
```

## Not claimed

- Exactly-once wire delivery.
- Sustained multi-process load.
- Closure of #10 / #64.

Peer-death companion: [21-scheduled-dispatch-peer-death-drain.md](21-scheduled-dispatch-peer-death-drain.md).
