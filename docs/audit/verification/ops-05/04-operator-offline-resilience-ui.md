# OPS-05 operator offline resilience UI

Dated 2026-12-02 (Asia/Colombo). Frontend residual for [#34](https://github.com/Suthankan1/voltgrid/issues/34) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Operator `/offline` chrome over landed Station GraphQL `offlineResilienceStatus` (+ optional `offlineDisconnectDisposition` probe).
2. Fail-closed: charger offline capability and live dispatch while offline stay DISABLED.
3. PENDING disconnects never invent definitive billing; reconciliation candidates are not settlement.
4. Workspace nav entry; no hardware offline-start enablement in this slice.

## Evidence

```bash
cd apps/operator-web
node --test tests/offline-resilience-model.test.mjs tests/routes.test.mjs tests/shell.test.mjs
# pass
```

## Not claimed

- Hardware local-list / universal offline start
- Automated PAY-06 billing on reconnect
- Closure of #34 / #64
- Partner/OCPI/CommercialActivationGate enablement
