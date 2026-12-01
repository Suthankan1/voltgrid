# CORE-04 status freshness foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#21](https://github.com/Suthankan1/voltgrid/issues/21).

## Scope

1. Policy: connector `statusUpdatedAt` is authoritative observed-at; projection lag metrics remain separate and are not treated as charger-observed time.
2. Shared threshold `voltgrid.station.stale-after-seconds` (default 600) plus `voltgrid.station.connector-status-max-future-skew-seconds` (default 120).
3. `ConnectorStatusFreshnessEvaluator` classifies `FRESH` / `STALE` / `UNKNOWN`; `definitivelyAvailable` is true only for `AVAILABLE` + `FRESH`.
4. GraphQL `StationConnector` exposes `statusFreshness` and `definitivelyAvailable` without inventing observations.

Commercial activation stays counsel-gated; this slice does not wire `CommercialActivationGate`. See `docs/compliance/external-counsel-gates.md`.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=ConnectorStatusFreshnessEvaluatorTests,StationGraphQlControllerTests test
# BUILD SUCCESS
```

## Not claimed

- Operator UI trust labels / discovery productization
- Separate per-datatype thresholds beyond the shared station stale window
- Measured stale-rate SLOs or projection lag dashboards as product claims
- Closure of #21
