# AUTH-02 offline idToken lifecycle — tip regression

Dated 2026-12-02 (Asia/Colombo). Product foundation residual for AUTH-01 deferred offline idToken / local-list ([#22](https://github.com/Suthankan1/voltgrid/issues/22)) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #22).

Tip-refreshes [01-offline-id-token-local-list-foundation.md](01-offline-id-token-local-list-foundation.md) and [02-offline-id-token-graphql-surface.md](02-offline-id-token-graphql-surface.md) on current `main`: `OfflineLocalListMode.DISABLED` continues to block OCPP `SendLocalList` and charger offline idToken accept. AUTH-01 online fingerprint lifecycle remains separate. OPS-05 `ChargerOfflineCapabilityMode` stays DISABLED. Partner/OCPI/payment/`CommercialActivationGate` remain **DISABLED**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `376bd885` (post `#378` AUTH-01 tip recreate on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Offline local-list gate | `OfflineLocalListMode.DISABLED` | `OfflineIdTokenLocalListPolicyService` |
| Policy denies sync | `maySyncLocalListToCharger` / offline authorize | Unit tests |
| GraphQL surface | `offlineIdTokenLocalListStatus` | Controller + schema |
| Operator policy mirror | `offline-id-token-policy.ts` | Node test |
| Live / commercial gates | Stay DISABLED — no SendLocalList, no CommercialActivation | Explicit non-claim |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=OfflineIdTokenLocalListPolicyServiceTests,OfflineIdTokenLocalListGraphQlControllerTests test

cd ../../apps/operator-web
node --test tests/offline-id-token-policy.test.mjs

python3 tests/infrastructure/verify-auth02-offline-id-token-contract.py
```

## Coordination

- Avoids open recreation peers (`#376` VG-206 / `#377` CORE-03 / `#379` ENR-01 / `#380` OPS-04) and other open tip PRs.
- AUTH-01 tip `#378` landed on tip; this residual covers deferred offline idToken local-list only.

## Not claimed

- Closure of [#22](https://github.com/Suthankan1/voltgrid/issues/22) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Live `SendLocalList` / hardware local-list enablement
- Physical RFID offline accept
- Enablement of `CommercialActivationGate` or OPS-05 charger offline mode
