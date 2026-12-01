# VG-204 independently scheduled multi-instance relay

Evidence for residual VG-204 work under closed milestone [#6](https://github.com/Suthankan1/voltgrid/issues/6) / master [#64](https://github.com/Suthankan1/voltgrid/issues/64). Builds on ownership evidence in [04-multi-instance-relay-ownership.md](./04-multi-instance-relay-ownership.md) and same-aggregate claim ordering in [08-same-aggregate-outbox-claim-ordering.md](./08-same-aggregate-outbox-claim-ordering.md).

## Gap closed

Prior multi-instance evidence called `OutboxRelayService.relayNext` manually with `voltgrid.kafka.outbox.relay-enabled=false`. Production path uses `OutboxRelayScheduler` on each instance. This slice verifies:

1. Two independent Spring contexts with **real schedulers** enabled.
2. Same-aggregate Kafka produce order under concurrent schedulers (E1 before E2 for Station A; Station B still drains).
3. Surviving scheduler drains remaining work after one context is closed.

## Implementation notes

- No production relay code change required for this slice: head-of-aggregate claim (ADR 0017) plus existing `OutboxRelayScheduler` are sufficient.
- Suite: `OutboxMultiInstanceScheduledRelayIntegrationTests`.
- Config under test: `relay-enabled=true`, `poll-delay-ms=50`, shared Testcontainers PostgreSQL + Kafka (3 partitions).

## Matrix

| Scenario | Expected | Status |
|---|---|---|
| Dual schedulers + E1/E2 same aggregate + E3 other | All published; Station A Kafka offsets ordered E1 then E2; Station B present | Covered by test |
| Close instance A; seed via B | Instance B scheduler publishes all remaining rows without silent loss; same-aggregate order retained | Covered by test |
| Claiming context dies while holding `FOR UPDATE` | Live dual schedulers publish the released row | Covered by test |
| Eight distinct aggregates inserted via both contexts | All published to Kafka without silent loss | Covered by test |

## Classification

| Item | Status |
|---|---|
| Independently scheduled multi-instance relay + peer death recovery | production-engineering complete (this slice) |
| VG-204 failure/retry/DLT/quarantine + operator replay completeness | partial — next slices |
| Consumer receipt integrity residuals | partial — next slices |

## Command

```bash
cd services/station-service
./mvnw -Dtest=OutboxMultiInstanceScheduledRelayIntegrationTests test
```

Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6), [#64](https://github.com/Suthankan1/voltgrid/issues/64).
