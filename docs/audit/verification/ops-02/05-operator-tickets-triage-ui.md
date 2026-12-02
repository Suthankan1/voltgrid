# OPS-02 operator tickets triage UI

Dated 2026-12-02 (Asia/Colombo). Operator Web triage chrome for [#35](https://github.com/Suthankan1/voltgrid/issues/35) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. `/tickets` workspace route with primary nav entry.
2. Operations GraphQL `OperatorOperationalTicketsTriage` fetch (`operationalTicketPartnerMode` + `operationalTickets`).
3. Fail-closed partner gate presentation — `PartnerIntegrationMode` stays DISABLED; bridge and observability auto-intake never enabled in UI even if GraphQL claims ENABLED.
4. Empty vs unavailable vs live queue states without inventing ticket rows.
5. Focused unit tests for policy/model/components; GraphQL fixture coverage for e2e shell/cross-browser.

## Evidence

```bash
cd apps/operator-web
node --test tests/operational-tickets-model.test.mjs tests/operational-tickets-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs
# pass
```

## Not claimed

- Ticket intake / assign / resolve / close mutation chrome
- Alertmanager auto-ticket creation
- Paid/async customer messaging (OPS-03)
- Closure of #35 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
