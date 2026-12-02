# AUTH-02 offline idToken GraphQL / operator policy surface

Dated 2026-12-02 (Asia/Colombo). Product surface residual for AUTH-01 deferred offline policy ([#22](https://github.com/Suthankan1/voltgrid/issues/22)) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Query `offlineIdTokenLocalListStatus` — tenant `ORG_READ`; reports `OfflineLocalListMode.DISABLED`.
2. `sendLocalListEnabled` / `localListSyncAllowed` / `offlineIdTokenAuthorizationAllowed` always false while DISABLED.
3. `commercialActivationWired` always false.
4. Operator-web `offline-id-token-policy` mirrors the gate.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=OfflineIdTokenLocalListGraphQlControllerTests,OfflineIdTokenLocalListPolicyServiceTests test

cd ../../apps/operator-web
node --test tests/offline-id-token-policy.test.mjs
```

## Not claimed

- Live SendLocalList hardware path
- Closure of #22 / #64
