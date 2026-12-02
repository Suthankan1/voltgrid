# DRV-10 driver localization UI

Dated 2026-12-02 (Asia/Colombo). Frontend residual for [#28](https://github.com/Suthankan1/voltgrid/issues/28) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Driver PWA `/language` chrome over landed Station GraphQL `localizationStatus` + `localizationCatalog`.
2. Fail-closed presentation: `UNVERIFIED_BY_NATIVE_REVIEW`; native-speaker claim stays false even if server echoes true.
3. Locale preference resolution for `en` / `si` / `ta` with Accept-Language fallback to English (no invented locales).
4. Secondary shell link (not a primary tab).

## Evidence

```bash
cd apps/driver-web
node --test tests/localization-policy.test.mjs tests/driver-shell-foundation.test.mjs
# pass
```

## Not claimed

- Native-speaker or counsel legal sign-off of Sinhala/Tamil copy
- Full shell string replacement for every driver page
- Closure of #28 / #64
- Partner/OCPI/CommercialActivationGate enablement
