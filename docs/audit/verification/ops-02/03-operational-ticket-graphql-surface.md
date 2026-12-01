# OPS-02 operational ticket GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#35](https://github.com/Suthankan1/voltgrid/issues/35) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Operations GraphQL queries `operationalTicketPartnerMode`, `operationalTickets`, `operationalTicket`.
2. Mutations `intakeOperationalTicket` + assign/resolve/close/reopen with optimistic `expectedVersion`.
3. `PartnerIntegrationMode` stays DISABLED; observability auto-intake and offline-only fault inference remain rejected.
4. Tenant-scoped via active organization context (same gate as station status).

## Evidence

```bash
cd services/operations-service
./mvnw -Dtest=OperationalTicketIntakeServiceTests,OperationalTicketTransitionServiceTests,OperationalTicketGraphQlControllerTests,StationStatusGraphQlControllerTests test
# BUILD SUCCESS
```

## Not claimed

- Operator UI triage queue chrome
- Alertmanager auto-ticket creation
- Paid/async customer messaging (OPS-03)
- Closure of #35 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
