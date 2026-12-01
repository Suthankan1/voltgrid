# INT-03 — JPA partner API store

- **Refs**: [#44](https://github.com/Suthankan1/voltgrid/issues/44), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #44)
- **Closes residual from**: [01-partner-api-readiness.md](01-partner-api-readiness.md) — Flyway V50 existed while runtime used `InMemoryPartnerApiStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaPartnerApiStore` on `partner_api_clients`, `partner_webhook_subscriptions`, `partner_api_idempotency_keys` |
| In-memory demotion | `InMemoryPartnerApiStore` unit-test only |
| Live gate | Remains `PartnerApiActivationMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaPartnerApiStoreIntegrationTests,PartnerApiReadinessServiceTests,PartnerApiMigrationTests test
```

## Not claimed

- Live partner traffic or webhook delivery; closure of #64
