# HOST-01 — JPA site-host assignment store

- **Refs**: [#38](https://github.com/Suthankan1/voltgrid/issues/38), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #38)
- **Closes residual from**: [01-site-host-portal-foundation.md](01-site-host-portal-foundation.md) — Flyway V34 existed while runtime used `InMemorySiteHostAssignmentStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaSiteHostAssignmentStore` on `site_host_assignments` |
| In-memory demotion | `InMemorySiteHostAssignmentStore` unit-test only |
| Finance gate | Remains `HostFinanceViewMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaSiteHostAssignmentStoreIntegrationTests,HostPortalQueryServiceTests,SiteHostAssignmentMigrationTests test
```

## Not claimed

- Finance-enabled host views; closure of #38/#64
