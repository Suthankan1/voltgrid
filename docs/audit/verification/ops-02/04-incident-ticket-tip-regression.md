# OPS-02 — incident/ticket tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#35](https://github.com/Suthankan1/voltgrid/issues/35) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #35).

Original cells foundation [01-…](01-operational-ticket-foundation.md), Postgres store [02-…](02-postgres-ticket-store.md), GraphQL [03-…](03-operational-ticket-graphql-surface.md). Re-verifies tenant-scoped intake/transitions, optimistic versioning, and **gates DISABLED**: `PartnerIntegrationMode.DISABLED`, no offline-only fault inference, no observability auto-intake, `CommercialActivationGate` unwired.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `d3c11be8bb934d2fa8637d1d7f035dd0f9a504ff` (`d3c11be8` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema tickets + append-only transitions | Flyway `V8__operational_ticket_foundation.sql` | `OperationalTicketMigrationTests` |
| Intake rejects offline→fault + alert auto-intake | `OperationalTicketIntakeService` | `OperationalTicketIntakeServiceTests` |
| Guarded OPEN→ASSIGNED→RESOLVED→CLOSED (+ reopen) + version | `OperationalTicketTransitionService` | `OperationalTicketTransitionServiceTests` |
| GraphQL queries/mutations tenant-scoped | `OperationalTicketGraphQlController` | `OperationalTicketGraphQlControllerTests` |
| Partner bridge + auto-intake DISABLED | `OperationalTicketPartnerModeView.current` | Static gate |
| CommercialActivationGate unwired | Ticket intake/controller path | Static gate |

## Automated evidence

```bash
python3 tests/infrastructure/verify-ops-02-incident-ticket-contract.py

cd services/operations-service
./mvnw -Dtest=OperationalTicketIntakeServiceTests,OperationalTicketTransitionServiceTests,OperationalTicketGraphQlControllerTests,OperationalTicketMigrationTests test
```

## Coordination

- Avoids open `#308` `#316` `#319` `#321` `#322` `#324` `#327` `#334` `#335` `#337`–`#344`.
- Avoids Worker B PAY-01 and Worker C DRV-10 / AUTH-01 / IaC lanes.
- Does not collide with OPS-05 tip `#343` or CORE tip residuals.

## Explicit non-claims

- Operator UI triage queue chrome / OPS-03 messaging
- Alertmanager auto-ticket creation
- Partner/OCPI/payment enablement
- Closure of #35 / #64
- `CommercialActivationGate` (remains unwired; gates DISABLED)
