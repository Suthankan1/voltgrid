# AUTH-02 offline idToken / local-list foundation

Dated 2026-12-02 (Asia/Colombo). Technical residual deferred from AUTH-01 ([#22](https://github.com/Suthankan1/voltgrid/issues/22)) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. `OfflineLocalListMode.DISABLED` — explicit gate that OCPP `SendLocalList` / charger-side local authorization list sync is not live.
2. `OfflineIdTokenLocalListPolicyService` — `maySyncLocalListToCharger` / `mayAuthorizeIdTokenFromLocalListOffline` always false while DISABLED.
3. Distinct from AUTH-01 online fingerprint issue/revoke/assign and from OPS-05 `ChargerOfflineCapabilityMode`.

`CommercialActivationGate`, partner/OCPI/payments remain unwired/disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=OfflineIdTokenLocalListPolicyServiceTests,OfflineIdTokenLocalListGraphQlControllerTests test

cd ../../apps/operator-web
node --test tests/offline-id-token-policy.test.mjs
```

## Not claimed

- Live `SendLocalList` / hardware local-list enablement
- Physical RFID offline accept on chargers
- Closure of #22 / #64
