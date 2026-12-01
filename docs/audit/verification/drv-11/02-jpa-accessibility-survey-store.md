# DRV-11 — JPA accessibility survey store

- **Refs**: [#54](https://github.com/Suthankan1/voltgrid/issues/54), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #54)
- **Closes residual from**: [01-accessibility-discovery-foundation.md](01-accessibility-discovery-foundation.md) — Flyway V42 existed while runtime used `InMemoryAccessibilitySurveyStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaAccessibilitySurveyStore` on `site_accessibility_surveys` |
| In-memory demotion | `InMemoryAccessibilitySurveyStore` unit-test only |
| Inference gate | Remains `AccessibilityInferenceMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaAccessibilitySurveyStoreIntegrationTests,AccessibilitySurveyServiceTests,AccessibilitySurveyMigrationTests test
```

## Not claimed

- Map UI / assistive-tech QA; closure of #54/#64
