# PAY-02 — JPA licensed-gateway payment intent store

- **Refs**: [#26](https://github.com/Suthankan1/voltgrid/issues/26), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #26)
- **Closes residual from**: [01-licensed-gateway-foundation.md](01-licensed-gateway-foundation.md) — Flyway V56 existed while runtime used `InMemoryLicensedGatewayStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaLicensedGatewayStore` on `licensed_gateway_payment_intents` |
| In-memory demotion | `InMemoryLicensedGatewayStore` unit-test only |
| Live capture | Remains `GatewayLiveMode.DISABLED` / `live_capture_authorized=false` |
| PCI | No PAN/CVV columns or fields |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=JpaLicensedGatewayStoreIntegrationTests,LicensedGatewayServiceTests,LicensedGatewayMigrationTests test
```

## Not claimed

- Licensed provider approval or live capture enablement
- CommercialActivationGate wiring
- Closure of #26 / #64
