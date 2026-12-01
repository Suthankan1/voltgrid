# DRV-11 accessibility discovery foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#54](https://github.com/Suthankan1/voltgrid/issues/54).

## Scope

1. Flyway `V42__site_accessibility_survey_foundation.sql` — surveyed attributes with UNKNOWN/VERIFIED_YES/VERIFIED_NO.
2. `AccessibilitySurveyService` — record/supersede surveys, verified wheelchair filter, stale exclusion.
3. `AccessibilityInferenceMode.DISABLED` — photos/charger type never invent attributes.
4. Driver-web policy mirrors the gate.

Partner/OCPI/payments/`CommercialActivationGate`/`ReimbursementPayoutMode` stay disabled.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=AccessibilitySurveyServiceTests,AccessibilitySurveyMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/accessibility-discovery-policy.test.mjs
# pass
```

## Not claimed

- Full map UI / screen-reader QA with drivers with disabilities (external)
- Closure of #54
