# OPS-02 operational ticket foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#35](https://github.com/Suthankan1/voltgrid/issues/35).

## Scope

1. Flyway `V8__operational_ticket_foundation.sql` in operations-service — tickets + append-only transitions.
2. `OperationalTicketIntakeService` — complaint/operator intake with reference, owner, status, timestamps; rejects offline-only fault inference and observability auto-intake.
3. `OperationalTicketTransitionService` — guarded OPEN→ASSIGNED→RESOLVED→CLOSED (+ reopen); optimistic version concurrency.
4. `PartnerIntegrationMode.DISABLED`; notification port is no-op (OPS-03 deferred).

Partner APIs, OCPI, payments, and `CommercialActivationGate` remain disabled/unwired.

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=OperationalTicketIntakeServiceTests,OperationalTicketTransitionServiceTests,OperationalTicketMigrationTests test
# BUILD SUCCESS
```

## Not claimed

- GraphQL/operator UI triage queue
- Alertmanager auto-ticket creation
- Closure of #35
