# PAY-01 — Operator tariff UI

Dated 2026-12-02 (Asia/Colombo). Frontend residual over landed Station GraphQL
`tariffVersions` on tip after #439.
Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

## Scope

1. Operator `/tariffs` chrome over `tariffVersions`.
2. Fail-closed: payment capture stays DISABLED; published component mutation never enables.
3. Unavailable ≠ empty; no invented organization id.
4. Workspace nav entry only; no quote mutation / tariff editor chrome.

## Evidence

```bash
cd apps/operator-web
node --test tests/tariff-policy.test.mjs tests/tariff-model.test.mjs
# pass
```

## Not claimed

- Tariff editor / createTariffQuote chrome
- Licensed payment capture / counsel tax instruments
- Closure of #24 / #64
