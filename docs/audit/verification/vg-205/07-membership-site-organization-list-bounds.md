# VG-205 — Membership, site, and organization list DB bounds

- **Refs**: [#7](https://github.com/Suthankan1/voltgrid/issues/7) only (do not reopen)
- **Base**: main `68e7221` (after #125)
- **Preserves**: #116 station bounds, #120 transaction/meter bounds

## Change

Station GraphQL administrative lists use database `Pageable` with stable `ORDER BY id`:

| Field | Behavior |
| --- | --- |
| `organizationMembers` | `findByOrganizationIdOrderByIdAsc(..., Pageable)` |
| `sites` | `findByOrganizationIdOrderByIdAsc(..., Pageable)` |
| `organizations` | Platform admin: `findAllByOrderByIdAsc`; member path: capped membership probe then `findByIdInAndStatusOrderByIdAsc` |

Optional `page`/`size` arguments. Unpaginated requests cap at 500. Explicit page size max 100.

## Tests

```bash
cd services/station-service
./mvnw -Dtest=GraphQlBoundedDataAccessIntegrationTests test
# Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
```

New cases: `pagesOrganizationMembersAndSitesFromTheDatabase`, `pagesOrganizationsForPlatformAdminFromTheDatabase`.

## Not claimed

- Station GraphQL alias/complexity parity with Operations.
- Command history GraphQL field (commands already Pageable in service layer only).
- Retention activation (#18), restore+replay boot drill, Station EXPLAIN plans.
- Closure of #7.
