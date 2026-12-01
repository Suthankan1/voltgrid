# PAY-03 — JPA LANKAQR store

- **Refs**: [#49](https://github.com/Suthankan1/voltgrid/issues/49), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #49)
- **Closes residual from**: [01-lankaqr-foundation.md](01-lankaqr-foundation.md) — Flyway V54 existed while runtime used `InMemoryLankaQrStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaLankaQrStore` on `lankaqr_payment_intents` |
| In-memory demotion | `InMemoryLankaQrStore` unit-test only |
| Live gate | Remains `LankaQrCaptureMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaLankaQrStoreIntegrationTests,LankaQrServiceTests,LankaQrMigrationTests test
```

## Not claimed

- Live acquirer capture; closure of #64
