# AUTH-02 offline idToken operator UI

Dated 2026-12-02 (Asia/Colombo). Frontend residual for AUTH-01 deferred offline policy ([#22](https://github.com/Suthankan1/voltgrid/issues/22)) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Operator `/admin/offline-local-list` chrome over landed Station GraphQL `offlineIdTokenLocalListStatus`.
2. Fail-closed: `OfflineLocalListMode` stays DISABLED; SendLocalList and offline idToken authorize never enable.
3. `commercialActivationWired` stays false in presentation.
4. Admin nav entry only; no hardware sync mutation chrome.

## Evidence

```bash
cd apps/operator-web
node --test tests/offline-id-token-policy.test.mjs tests/offline-id-token-model.test.mjs
# pass
```

## Not claimed

- Live SendLocalList hardware path
- Closure of #22 / #64
- Partner/OCPI/CommercialActivationGate enablement
