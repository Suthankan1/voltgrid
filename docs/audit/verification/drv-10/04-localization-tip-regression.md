# DRV-10 localization — tip regression

Dated 2026-12-02 (Asia/Colombo). Phase C residual for [#28](https://github.com/Suthankan1/voltgrid/issues/28) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #28).

Tip-refreshes [01-localization-architecture-foundation.md](01-localization-architecture-foundation.md) and [03-localization-graphql-surface.md](03-localization-graphql-surface.md) on current `main`: shared `en`/`si`/`ta` catalogs, missing-key completeness, LKR/`Asia/Colombo` formatters, and GraphQL `localizationStatus` / `localizationCatalog` / `resolveLocalizationLocale` remain architecture-only with `UNVERIFIED_BY_NATIVE_REVIEW`. Native-speaker / counsel legal sign-off stays **DISABLED** / unclaimed.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332` (post `#344`/`#345` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Supported locales | `en` / `si` / `ta` | `apps/operator-web/src/i18n/locales.ts` |
| Catalog completeness | `missingKeys` / `assertCatalogComplete` | `catalog.ts` + `i18n-foundation.test.mjs` |
| Review gate | `TRANSLATION_REVIEW_STATUS = UNVERIFIED_BY_NATIVE_REVIEW` | Operator i18n + `LocalizationCatalogService` |
| Native claim | `nativeReviewClaimed() == false` | Station localization service |
| GraphQL surface | `localizationStatus` / `localizationCatalog` / `resolveLocalizationLocale` | Controller + schema |
| Formatters | `formatLkr` + `si-LK`/`ta-LK` + `Asia/Colombo` | `format.ts` |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/i18n-foundation.test.mjs

cd ../../services/station-service
./mvnw -Dtest=LocalizationGraphQlControllerTests test

python3 tests/infrastructure/verify-drv10-localization-contract.py
```

## Coordination

- Avoids open peer lanes and Worker A frontend redesign / Worker B OPS-05 (`#343`).
- Docs + static Mac gate only — no operator shell redesign.

## Not claimed

- Closure of [#28](https://github.com/Suthankan1/voltgrid/issues/28) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Native-speaker or counsel legal sign-off of Sinhala/Tamil copy
- Full driver PWA trilingual journeys
- Enablement of any commercial / licensed payment gate
