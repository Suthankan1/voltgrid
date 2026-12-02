# PAY-02 — Operator licensed gateway UI

Dated 2026-12-02 (Asia/Colombo). Frontend residual over landed Station GraphQL
`licensedGatewayStatus` on tip after #433.
Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

## Scope

1. Operator `/gateway` chrome over `licensedGatewayStatus`.
2. Fail-closed: `GatewayLiveMode` stays DISABLED; live capture and PAN/CVV never enable.
3. Unavailable ≠ empty; no invented organization id.
4. Workspace nav entry only; no live capture mutation chrome.

## Evidence

```bash
cd apps/operator-web
node --test tests/gateway-policy.test.mjs tests/gateway-model.test.mjs
# pass
```

## Not claimed

- Licensed provider approval / live capture enablement
- Closure of #26 / #64
- Partner/OCPI/CommercialActivationGate enablement
