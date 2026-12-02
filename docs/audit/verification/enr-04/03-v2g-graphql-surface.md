# ENR-04 — V2G / demand-response GraphQL surface

- **Refs**: [#62](https://github.com/Suthankan1/voltgrid/issues/62), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #62)
- **Builds on**: [02-jpa-v2g-store.md](02-jpa-v2g-store.md)

## Change

| Item | Delivery |
|---|---|
| Status query | `v2gStatus` — `activationMode=DISABLED` |
| Reads | `v2gProgramEnrollment`, `v2gProgramEnrollmentsBySite` |
| Mutation | `enrollV2gProgram` |
| Gate | Grid export / bidirectional dispatch stay DISABLED |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=V2gGraphQlControllerTests test
```

## Not claimed

- Live grid export; bidirectional dispatch; closure of #64

Tip regression: [04-v2g-tip-regression.md](04-v2g-tip-regression.md).
