# VG-205 — Page-size rejection, list indexes, selective optimistic lock

- **Refs**: [#7](https://github.com/Suthankan1/voltgrid/issues/7), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #7)
- **Base**: main after #188 (`a3cd55a`)

## Change

| Item | Delivery |
|---|---|
| Explicit page-size contract | Shared `PageBounds` + `InvalidPageSizeException` → GraphQL `INVALID_PAGE_SIZE` (Ops parity). Silent clamp removed for explicit sizes. |
| Unpaginated compatibility | Omitted `page`/`size` still capped at 500 via DB-side page. |
| `networkTransactions` | Additive optional `page`/`size`; single DB page when provided. |
| Covering indexes | Flyway `V58__vg205_list_indexes_and_row_versions.sql` for org/id ordered lists + transactions started ordering. |
| Selective `@Version` | `organization_memberships.row_version` only. Stations keep generation/sequence fencing — `JpaStationWriter` rebuilds detached rows and cannot carry JPA versions safely. |

## Tests

```bash
cd services/station-service
./mvnw -Dtest=GraphQlBoundedDataAccessIntegrationTests,AdministrativeAuditServiceTests,OrganizationMembershipOptimisticLockIntegrationTests,Vg205ListIndexAndRowVersionMigrationTests,StationGraphQlWorkloadIntegrationTests,StationCommandLifecycleIntegrationTests test
```


## Tip follow-up

Post–GraphQL-drain DRV list parity + tip regression: [13-page-limits-indexes-optimistic-lock-tip-regression.md](13-page-limits-indexes-optimistic-lock-tip-regression.md).

## Not claimed

- Application restore+replay boot drill and retention scheduler activation (owner-approved policy still required) — see `10-…` / `12-…`.
- Closure of #7 / #64.
