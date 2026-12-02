# DRV-11 — Accessibility survey GraphQL surface

- **Refs**: [#54](https://github.com/Suthankan1/voltgrid/issues/54), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #54)
- **Builds on**: [02-jpa-accessibility-survey-store.md](02-jpa-accessibility-survey-store.md)

## Change

| Item | Delivery |
|---|---|
| Status gate | `accessibilitySurveyStatus` — inference DISABLED; UNKNOWN ≠ NO |
| Reads | `siteAccessibilitySurvey`, `verifiedWheelchairAccessibleSites` |
| Mutation | `recordAccessibilitySurvey` — explicit attributes only |
| Auth | `ORG_READ` / `ORG_MANAGE` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=AccessibilitySurveyGraphQlControllerTests,AccessibilitySurveyServiceTests test
```

## Not claimed

- Photo/charger-type inference enablement
- Closure of #54 / #64

Tip regression: [04-accessibility-survey-tip-regression.md](04-accessibility-survey-tip-regression.md).
