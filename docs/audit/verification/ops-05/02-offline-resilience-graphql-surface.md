# OPS-05 offline resilience GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#34](https://github.com/Suthankan1/voltgrid/issues/34) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Queries `offlineResilienceStatus` and `offlineDisconnectDisposition`.
2. `ChargerOfflineCapabilityMode` and `LiveHardwareDispatchMode` stay DISABLED.
3. Universal offline start and remote dispatch while offline remain false; PENDING disconnects stay uncertain for billing.
4. Tenant-scoped via `TenantAuthorizationService`.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=OfflineResilienceGraphQlControllerTests,OfflineResiliencePolicyServiceTests test
# BUILD SUCCESS
```

## Not claimed

- Hardware local-list / offline start
- Automated PAY-06 billing on reconnect
- Closure of #34 / #64

Tip regression: [03-offline-resilience-tip-regression.md](03-offline-resilience-tip-regression.md).
