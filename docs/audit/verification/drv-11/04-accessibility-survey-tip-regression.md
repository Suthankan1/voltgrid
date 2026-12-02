# DRV-11 — accessibility survey tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#54](https://github.com/Suthankan1/voltgrid/issues/54) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #54).

Original cells [01-…](01-accessibility-discovery-foundation.md), [02-…](02-jpa-accessibility-survey-store.md), [03-…](03-accessibility-survey-graphql-surface.md). Re-verifies explicit surveyed attributes and **gates DISABLED** (`AccessibilityInferenceMode.DISABLED`; photo/charger-type inference off; `UNKNOWN` stays distinct from `VERIFIED_NO`).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `06154082a6ceb7ac6100a731867e1fe2398ab4e3` (`#375` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema surveys | Flyway `V42__site_accessibility_survey_foundation.sql` | Migration tests |
| Inference DISABLED | `AccessibilitySurveyService.INFERENCE_MODE` | Unit + GraphQL |
| UNKNOWN ≠ NO | Status `unknownDistinctFromNo=true` | GraphQL asserts |
| Verified wheelchair filter | Only `VERIFIED_YES` | GraphQL list test |
| Driver policy mirror | `accessibility-discovery-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-drv-11-accessibility-survey-contract.py

cd services/station-service
./mvnw -Dtest=AccessibilitySurveyServiceTests,AccessibilitySurveyMigrationTests,AccessibilitySurveyGraphQlControllerTests,JpaAccessibilitySurveyStoreIntegrationTests test

cd apps/driver-web
node --test tests/accessibility-discovery-policy.test.mjs
```

## Coordination

- Avoids open PRs including AUTH-02 and peer inventory; skips PAY-07 / INT-04 / ENR-03 / MIC-01.

## Explicit non-claims

- Photo/charger-type inference enablement
- Full map UI / screen-reader QA with drivers with disabilities
- Closure of #54 / #64
