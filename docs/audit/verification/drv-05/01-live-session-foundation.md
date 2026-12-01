# DRV-05 live charging session foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#32](https://github.com/Suthankan1/voltgrid/issues/32).

## Scope

1. `DeliveredEnergyCalculator` — positive register deltas / interval sums only; never treat cumulative register as session energy; no fabricated zero.
2. `DriverLiveSessionProjectionService` — ownership-gated live snapshot with energy/power/SoC/elapsed/freshness and estimate-only cost; `LiveSessionTransportMode.POLL_ONLY`; `LiveSessionPaymentDisplayMode.DISABLED`.
3. Driver-web `live-session-policy` mirrors poll-only + no payment success; stale/unknown not definitive.

`LiveHardwareDispatchMode`, map tiles, and licensed payments remain disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=DeliveredEnergyCalculatorTests,DriverLiveSessionProjectionServiceTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/live-session-policy.test.mjs
# pass
```

## Not claimed

- GraphQL driver live-session API / streaming
- Immutable driver ownership persistence (#33)
- Closure of #32
