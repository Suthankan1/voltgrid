# VG-208 — Dual-context scheduled dispatch peer-death drain

- **Refs**: [#64](https://github.com/Suthankan1/voltgrid/issues/64), [#10](https://github.com/Suthankan1/voltgrid/issues/10) only (non-closing; do not reopen #10)
- **Main tip at evidence**: `4bd9e310` (`4bd9e31067271fe6bfb47681f09183780e2cef5b`) — post `#335`/`#348`
- **When**: 2026-12-02 10:47 Asia/Colombo
- **Complements**: [19-scheduled-dispatch-drain-dual-context.md](19-scheduled-dispatch-drain-dual-context.md) (dual schedulers, no peer death); mirrors VG-204 [09-scheduled-multi-instance-relay.md](../vg-204/09-scheduled-multi-instance-relay.md) survivor drain

## Gap closed

Dossier `19-…` proves two live `StationCommandDispatchScheduler` contexts drain a recoverable command once without manual `recoverNext`. This slice adds the **peer-death** companion: after the seeding context closes, the surviving scheduler alone advances `REQUESTED` → one wire send → `PENDING`.

## Evidence

`DualContextStationCommandDispatchScheduledPeerDeathIntegrationTests`

| Cell | Assertion | Status |
| --- | --- | --- |
| Surviving scheduler after peer close | Recoverable REQUESTED → one send → PENDING; `sendAttempts == 1` | **Pass** |

Regression (unchanged):

| Cell | Suite | Status |
| --- | --- | --- |
| Independently scheduled dual drain | `DualContextStationCommandDispatchScheduledDrainIntegrationTests` | **Pass** |

```bash
cd services/station-service
./mvnw -Dtest=DualContextStationCommandDispatchScheduledPeerDeathIntegrationTests,DualContextStationCommandDispatchScheduledDrainIntegrationTests test
# PeerDeath: Tests run: 1, Failures: 0
# ScheduledDrain: Tests run: 1, Failures: 0
```

## Not claimed

- Exactly-once wire delivery
- Sustained multi-process load
- Closure of #10 / #64
- Hardware / live activation
