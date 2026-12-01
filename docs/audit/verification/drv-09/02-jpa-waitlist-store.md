# DRV-09 — JPA waitlist store

- **Refs**: [#56](https://github.com/Suthankan1/voltgrid/issues/56), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #56)
- **Closes residual from**: [01-waitlist-eta-foundation.md](01-waitlist-eta-foundation.md) — Flyway V45 existed while runtime used `InMemoryWaitlistStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaWaitlistStore` on `waitlist_entries` |
| In-memory demotion | `InMemoryWaitlistStore` unit-test only |
| Guaranteed start | Remains `GuaranteedStartTimeMode.DISABLED` (ETA always uncertain) |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaWaitlistStoreIntegrationTests,WaitlistServiceTests,WaitlistMigrationTests test
```

## Not claimed

- Notification dispatch UI; closure of #56/#64
