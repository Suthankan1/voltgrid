# DRV-10 — Localization GraphQL surface

- **Refs**: [#28](https://github.com/Suthankan1/voltgrid/issues/28), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #28)
- **Builds on**: [01-localization-architecture-foundation.md](01-localization-architecture-foundation.md)

## Change

| Item | Delivery |
|---|---|
| Status | `localizationStatus` — `UNVERIFIED_BY_NATIVE_REVIEW` |
| Catalog | `localizationCatalog` for `en`/`si`/`ta` critical keys |
| Resolve | `resolveLocalizationLocale` with English fallback |
| Claim | No native-speaker legal sign-off |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=LocalizationGraphQlControllerTests test
```

## Not claimed

- Native review; full UI wiring; closure of #64
