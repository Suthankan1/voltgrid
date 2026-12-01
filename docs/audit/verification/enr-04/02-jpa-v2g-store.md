# ENR-04 — JPA V2G / demand-response store

- **Refs**: [#63](https://github.com/Suthankan1/voltgrid/issues/63), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #63)
- **Closes residual from**: [01-v2g-demand-response-foundation.md](01-v2g-demand-response-foundation.md) — Flyway V49 existed while runtime used `InMemoryV2gStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaV2gStore` on `v2g_program_enrollments` |
| In-memory demotion | `InMemoryV2gStore` unit-test only |
| Live gate | Remains `V2gActivationMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaV2gStoreIntegrationTests,V2gServiceTests,V2gMigrationTests test
```

## Not claimed

- Live grid export / bidirectional dispatch; closure of #64
