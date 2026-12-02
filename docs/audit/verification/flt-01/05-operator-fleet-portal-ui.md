# FLT-01 operator fleet portal UI

Dated 2026-12-02 (Asia/Colombo). Operator Web fleet registry chrome for [#41](https://github.com/Suthankan1/voltgrid/issues/41) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. `/fleets` workspace route with primary nav entry.
2. Station GraphQL `OperatorFleetPortal` fetch (`fleetPortalStatus` + `fleets`).
3. Fail-closed finance/readiness presentation — `FleetFinanceViewMode` stays DISABLED; readiness claims never invented.
4. Empty vs unavailable vs live registry states without inventing fleets.
5. Focused unit tests; GraphQL fixture coverage for shell/cross-browser.

## Evidence

```bash
cd apps/operator-web
node --test tests/fleet-portal-policy.test.mjs tests/fleet-portal-model.test.mjs tests/fleet-portal-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs
# pass
```

## Not claimed

- Create/assign fleet mutation chrome
- Corporate billing agreement or reconciled cost exports
- Vehicle readiness SoC invention from MISSING/STALE
- Closure of #41 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
