# OPS-05 offline resilience foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#34](https://github.com/Suthankan1/voltgrid/issues/34).

## Scope

1. `OfflineResiliencePolicyService` — `ChargerOfflineCapabilityMode.DISABLED`; no universal offline start; no remote dispatch while station offline; PENDING→uncertain billing posture; session-known disconnects may queue reconciliation candidates (not settlement).
2. `OfflineResilienceReconciliationHook` + default no-op port (PAY-06 wiring deferred under authorized reconcile).
3. Driver-web `connectivity-resilience-policy` — charger offline ≠ PWA shell; financial offline cache remains off; live commands denied when app/station offline.

`LiveHardwareDispatchMode`, map tiles, and licensed payments stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=OfflineResiliencePolicyServiceTests,OfflineResilienceReconciliationHookTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/connectivity-resilience-policy.test.mjs
# pass
```

## Not claimed

- Hardware local-list / offline start on supported chargers
- Automated PAY-06 billing on reconnect
- Closure of #34
