# CORE-04 connector status freshness GraphQL policy

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#21](https://github.com/Suthankan1/voltgrid/issues/21) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. GraphQL `connectorStatusFreshnessPolicy` exposes stale/future-skew thresholds.
2. `staleCountsAsAvailable` and `commercialActivationWired` stay false.
3. Existing `StationConnector.statusFreshness` / `definitivelyAvailable` fields remain authoritative per connector.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=ConnectorStatusFreshnessGraphQlControllerTests,ConnectorStatusFreshnessEvaluatorTests test
# BUILD SUCCESS
```

## Not claimed

- Operator UI trust labels / discovery productization
- Measured stale-rate SLOs
- Closure of #21 / #64
- Commercial activation enablement

Tip regression: [03-status-freshness-tip-regression.md](03-status-freshness-tip-regression.md).
