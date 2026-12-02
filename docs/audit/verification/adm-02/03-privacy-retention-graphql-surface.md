# ADM-02 — Privacy / retention GraphQL surface

- **Refs**: [#18](https://github.com/Suthankan1/voltgrid/issues/18), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #18)
- **Builds on**: [01-pii-inventory-and-retention-dry-run.md](01-pii-inventory-and-retention-dry-run.md)

## Change

| Item | Delivery |
|---|---|
| Status | `privacyRetentionStatus` — destructive purge DISABLED |
| Dry-run | `dryRunPublishedOutboxRetention` — count only, `rowsDeleted=false` |
| Gate | No destructive personal-data purge mutation |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=PrivacyRetentionGraphQlControllerTests test
```

## Not claimed

- PDPA counsel verification; consent/export/erasure workflows; closure of #64
