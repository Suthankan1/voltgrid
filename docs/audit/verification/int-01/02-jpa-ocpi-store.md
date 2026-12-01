# INT-01 — JPA OCPI store

- **Refs**: [#45](https://github.com/Suthankan1/voltgrid/issues/45), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #45)
- **Closes residual from**: [01-ocpi-readiness.md](01-ocpi-readiness.md) — Flyway V51 existed while runtime used `InMemoryOcpiStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaOcpiStore` on `ocpi_credential_handshakes` |
| In-memory demotion | `InMemoryOcpiStore` unit-test only |
| Live gate | Remains `OcpiActivationMode.DISABLED` |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaOcpiStoreIntegrationTests,OcpiReadinessServiceTests,OcpiMigrationTests test
```

## Not claimed

- Live OCPI module sync; closure of #64
