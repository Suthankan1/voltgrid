# CORE-04 — status freshness tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#21](https://github.com/Suthankan1/voltgrid/issues/21) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #21).

Original cells [01-…](01-status-freshness-foundation.md) and [02-…](02-status-freshness-graphql-policy.md). Re-verifies observed-at freshness classification, definitive availability only for `AVAILABLE`+`FRESH`, GraphQL policy surface, and **gates DISABLED** (`staleCountsAsAvailable` / `commercialActivationWired` stay false). No fabricated observations.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `4bd9e31067271fe6bfb47681f09183780e2cef5b` (`#335`+`#348` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| FRESH / STALE / UNKNOWN from observed-at | `ConnectorStatusFreshnessEvaluator` + shared thresholds | `ConnectorStatusFreshnessEvaluatorTests` |
| Definitive availability only AVAILABLE+FRESH | `isDefinitivelyAvailable` | Evaluator tests + `StationConnectorView` |
| Policy GraphQL fail-closed | `connectorStatusFreshnessPolicy` | `ConnectorStatusFreshnessGraphQlControllerTests` |
| Gates DISABLED | `staleCountsAsAvailable=false`, `commercialActivationWired=false` | Static gate + GraphQL view |
| No invented observations | null/future-skew → UNKNOWN | Static + evaluator |

## Automated evidence

```bash
python3 tests/infrastructure/verify-core-04-status-freshness-contract.py

cd services/station-service
./mvnw -Dtest=ConnectorStatusFreshnessEvaluatorTests,ConnectorStatusFreshnessGraphQlControllerTests test
```

## Coordination

- Avoids `#308`, `#315`–`#316`, `#319`, `#321`–`#322`, `#324`, `#326`–`#327`, `#334`–`#335`, `#337`–`#340`, Worker A late-Accepted (`#339`), Worker C CORE-03 (`#340`).
- Does not claim OPS-01 UI (`#308`) or AUTH-01 RFID residual.

## Explicit non-claims

- Operator UI trust labels / discovery productization
- Measured stale-rate SLOs or projection lag dashboards as product claims
- Commercial activation enablement
- Closure of #21 / #64
