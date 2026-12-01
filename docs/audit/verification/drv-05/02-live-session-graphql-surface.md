# DRV-05 live session GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#32](https://github.com/Suthankan1/voltgrid/issues/32) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Station GraphQL `driverLiveSession(stationId, transactionId, organizationId)` over `DriverLiveSessionProjectionService`.
2. Ownership subject taken from authenticated `SecurityContext` (blank/missing → ownership-denied projection; no fabricated energy).
3. Authorization via tenant `SESSION_READ` when organization context is present.
4. `transportMode=POLL_ONLY`; `paymentDisplayMode=DISABLED`; estimated settlement cost not projected as available.
5. Driver-web `interpretLiveSessionSnapshot` refuses suspicious STREAMING/ENABLED/SETTLED payloads while gates stay off.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=DriverLiveSessionProjectionServiceTests,StationTransactionGraphQlControllerTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/live-session-policy.test.mjs
# pass
```

## Not claimed

- WebSocket / SSE live streaming transport
- Licensed payment success / settled cost UI
- Driver PWA live-session page chrome
- Closure of #32 / #64
- Any live payment / partner / OCPI / CommercialActivationGate enablement
