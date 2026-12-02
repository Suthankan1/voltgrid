# VG-204 — Equal-timestamp unsequenced projection fail-closed

Dated 2026-12-02 (Asia/Colombo). Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #6).

Closes the remaining **software** BUG-010 cell for legacy unsequenced applies: equal wall-clock timestamps without a causal `sequenceNumber` must not last-write-win based on Kafka arrival order.

Sequenced equal-timestamp ordering remains covered by `StationStatusCausalOrderingIntegrationTests` / [02-…](02-distributed-reliability-ordering-and-fencing.md).

## Change

| Item | Delivery |
|---|---|
| Unsequenced equal/older reject | `StationStatusProjectionEntity.apply(... sequenceNumber<=0)` requires `statusChangedAt.isAfter(...)` |
| Unit evidence | `StationStatusProjectionEntityTests` rejects equal-ts flips; accepts equal-ts when sequence advances |

## Tests

```bash
cd services/operations-service
./mvnw -Dtest=StationStatusProjectionEntityTests,StationStatusCausalOrderingIntegrationTests test
```

## Not claimed

- Closure of [#6](https://github.com/Suthankan1/voltgrid/issues/6) / [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Live cloud Kafka reorder campaigns
- Freeze attestation
