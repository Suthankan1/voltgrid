# DRV-10 localization architecture foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#28](https://github.com/Suthankan1/voltgrid/issues/28).

## Scope

1. `apps/operator-web/src/i18n` — shared `en` / `si` / `ta` catalogs for critical safety, complaint, price and charging keys.
2. Locale preference resolution with Accept-Language fallback to English; missing-key completeness checks.
3. `formatLkr` / `formatDateTime` using `en-LK` / `si-LK` / `ta-LK` and `Asia/Colombo`.
4. `TRANSLATION_REVIEW_STATUS = UNVERIFIED_BY_NATIVE_REVIEW` — no native-speaker or counsel legal sign-off claimed.

Operator visual design preserved (architecture only; no shell redesign). Payments/licensed gateway untouched.

## Evidence

```bash
cd apps/operator-web
pnpm test -- tests/i18n-foundation.test.mjs
# or: node --test tests/i18n-foundation.test.mjs
```

## Not claimed

- Native-speaker review of Sinhala/Tamil copy
- Full UI wiring for every operator page
- Driver PWA trilingual journeys
- Closure of #28
