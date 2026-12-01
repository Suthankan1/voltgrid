# INT-04 — JPA Plug & Charge store

- **Refs**: [#61](https://github.com/Suthankan1/voltgrid/issues/61), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #61)
- **Closes residual from**: [01-plug-and-charge-readiness.md](01-plug-and-charge-readiness.md) — Flyway V4 existed while runtime used `InMemoryPlugAndChargeStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaPlugAndChargeStore` on `plug_and_charge_certificates` |
| In-memory demotion | `InMemoryPlugAndChargeStore` unit-test only |
| Live gate | Remains `PlugAndChargeActivationMode.DISABLED` |

## Evidence

```bash
cd services/authorization-service
./mvnw -Dtest=JpaPlugAndChargeStoreIntegrationTests,PlugAndChargeReadinessServiceTests,PlugAndChargeMigrationTests test
```

## Not claimed

- Production PKI activation; ISO 15118 conformance; closure of #64
