# VG-204 dual-context fencing + equal-timestamp causal — tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #6).

Original cells: [05-dual-context-connection-fencing.md](05-dual-context-connection-fencing.md), [16-equal-timestamp-unsequenced-fail-closed.md](16-equal-timestamp-unsequenced-fail-closed.md), and sequenced equal-timestamp coverage in [02-…](02-distributed-reliability-ordering-and-fencing.md). This residual re-verifies both contracts on current `main` after the residual wave and adds a static Mac gate so generation fencing / BUG-010 equal-ts fail-closed cannot silently regress.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `904cf08423ce66bfb693f888c25043663aa1db8f` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Stale disconnect / frame / `sendCall` fencing | Dual Spring contexts + `connection_generation` | `DualContextStationConnectionFencingIntegrationTests` |
| Sequenced equal-timestamp causal order | Ops projection `sequenceNumber` | `StationStatusCausalOrderingIntegrationTests` |
| Unsequenced equal-timestamp reject | `!statusChangedAt.isAfter(...)` when `sequenceNumber <= 0` | `StationStatusProjectionEntityTests` |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=DualContextStationConnectionFencingIntegrationTests test

cd ../operations-service
./mvnw -Dtest=StationStatusProjectionEntityTests,StationStatusCausalOrderingIntegrationTests test

python3 tests/infrastructure/verify-vg204-fencing-causal-contract.py
```

## Not claimed

- Generation-check → frame-process TOCTOU (open `#413`)
- Peer-session dispatch defer (open `#402`)
- Closure of #6 / #64
- Freeze attestation
