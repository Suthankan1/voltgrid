# OPS-04 operator SLA analytics UI

Dated 2026-12-02 (Asia/Colombo). Operator Web analytics chrome for [#53](https://github.com/Suthankan1/voltgrid/issues/53) / Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. `/sla` workspace route with primary nav entry ("SLA analytics").
2. Operations GraphQL `OperatorSlaAnalytics` fetch (`slaAnalyticsStatus` + `slaMetrics`).
3. Fail-closed public uptime presentation — `PublicUptimeClaimMode` stays DISABLED; zero denominator never counts as perfect.
4. Empty vs unavailable vs live snapshot states without inventing ratios.
5. Focused unit tests; GraphQL fixture coverage for shell/cross-browser.

## Evidence

```bash
cd apps/operator-web
node --test tests/sla-analytics-model.test.mjs tests/sla-analytics-components.test.mjs tests/sla-analytics-policy.test.mjs tests/routes.test.mjs tests/shell.test.mjs
# pass
```

## Not claimed

- Trust Layer public uptime publication
- Observation-window create / metric compute mutation chrome
- Closure of #53 / #64
- Partner/OCPI/payment/CommercialActivationGate enablement
