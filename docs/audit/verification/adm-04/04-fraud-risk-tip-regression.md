# ADM-04 — fraud/risk tip regression (audit/review; no bulk audit export)

Dated 2026-12-02 (Asia/Colombo). Refs [#48](https://github.com/Suthankan1/voltgrid/issues/48) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #48).

Original cells [01-…](01-fraud-risk-foundation.md), [02-…](02-jpa-fraud-risk-store.md), [03-…](03-fraud-risk-graphql-surface.md). Re-verifies explainable fraud flags + manual review queue on tip with **gates DISABLED**: `AdverseActionMode.DISABLED`, `adverseActionApplied=false`, evidence redaction, and **no bulk audit/fraud export** mutation. `CommercialActivationGate` unwired.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `8082ade4a9483377ab5412bda52106b2b507d610` (`8082ade4` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Adverse action hard-DISABLED | `FraudRiskService.ADVERSE_ACTION_MODE` | Unit + static gate |
| Status gate | `FraudRiskStatusView.current` → allowed=false, manualReview=true | Static gate |
| Evidence redaction | `redactEvidence` server + operator policy | Tests |
| No bulk audit export | Operations GraphQL has no fraud/audit export mutation | Static gate |
| Manual review only | `reviewFraudRiskFlag` queue | GraphQL tests |

## Automated evidence

```bash
python3 tests/infrastructure/verify-adm-04-fraud-risk-contract.py

cd services/operations-service
./mvnw -Dtest=FraudRiskServiceTests,FraudRiskGraphQlControllerTests,FraudRiskMigrationTests test

cd apps/operator-web
node --test tests/fraud-risk-policy.test.mjs
```

## Coordination

- Avoids open `#308` `#319` `#321` `#322` `#324` `#327` `#334` `#337`–`#343` `#346` `#347` `#349`–`#361` (incl. `#354`–`#359`/`#361`).
- Avoids Worker B FLT-03 and Worker C INT-02 / AUTH / DRV-10 lanes.
- Distinct from ADM-05 settlement export (`#47`) and OPS-03 notifications `#361`.

## Explicit non-claims

- Automatic adverse action / approved detection-precision study
- Bulk audit log / fraud-evidence export downloads
- Closure of #48 / #64
- `CommercialActivationGate` (remains unwired; gates DISABLED)
