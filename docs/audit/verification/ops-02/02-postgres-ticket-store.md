# OPS-02 — PostgreSQL operational ticket store

- **Refs**: [#35](https://github.com/Suthankan1/voltgrid/issues/35), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #35)
- **Closes residual from**: [01-operational-ticket-foundation.md](01-operational-ticket-foundation.md) — Flyway V8 tables existed while runtime still used `InMemoryOperationalTicketStore`

## Change

| Item | Delivery |
|---|---|
| Durable store | `JpaOperationalTicketStore` implements `OperationalTicketStore` against `operational_tickets` / `operational_ticket_transitions` |
| Optimistic lock | Conditional UPDATE on `version`; stale writers raise `InvalidTicketTransitionException` |
| In-memory demotion | `InMemoryOperationalTicketStore` is unit-test only (no Spring `@Component`) |
| Partner/activation | `PartnerIntegrationMode.DISABLED`; notification port remains no-op; no CommercialActivationGate wiring |

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=JpaOperationalTicketStoreIntegrationTests,OperationalTicketIntakeServiceTests,OperationalTicketTransitionServiceTests,OperationalTicketMigrationTests test
# Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
```

## Not claimed

- GraphQL/operator UI triage queue
- Alertmanager auto-ticket creation
- Paid/async customer messaging (OPS-03)
- Closure of #35 / #64
