# PAY-03 — Operator LANKAQR UI

Dated 2026-12-02 (Asia/Colombo). Frontend residual over landed Station GraphQL
`lankaQrStatus` on tip after #403.
Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

## Scope

1. Operator `/lankaqr` chrome over `lankaQrStatus`.
2. Fail-closed: `LankaQrCaptureMode` stays DISABLED; live acquirer capture never enables.
3. Unavailable ≠ empty; no invented organization id.
4. Workspace nav entry only; no live capture mutation chrome.

## Evidence

```bash
cd apps/operator-web
node --test tests/lankaqr-policy.test.mjs tests/lankaqr-model.test.mjs
# pass
```

## Not claimed

- Bank/acquirer approval / live LANKAQR capture
- Closure of #49 / #64
- Partner/OCPI/CommercialActivationGate enablement
