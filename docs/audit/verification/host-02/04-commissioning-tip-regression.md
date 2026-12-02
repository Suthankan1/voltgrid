# HOST-02 — commissioning tip regression (CommercialActivation DISABLED/unwired)

Dated 2026-12-02 (Asia/Colombo). Refs [#39](https://github.com/Suthankan1/voltgrid/issues/39) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #39).

Original cells [01-…](01-commissioning-foundation.md), [02-…](02-jpa-commissioning-case-store.md), [03-…](03-commissioning-graphql-surface.md). Re-verifies versioned commissioning cases + activation gate on tip with **gates DISABLED**: `commercialActivationWired=false`, `CommercialActivationGate` unwired. Distinct from HOST-01 finance/settlement views.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `8082ade4a9483377ab5412bda52106b2b507d610` (`8082ade4` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Commercial activation unwired | `CommissioningActivationDecisionView` / `CommissioningCaseView` → wired=false | Static gate |
| Activation gate | `CommissioningActivationGate` APPROVED-only | Unit tests |
| Technician ≠ reviewer | `CommissioningCaseService.approve/reject` | Unit tests |
| Immutable versions | `commissioningCaseHistory` | GraphQL tests |
| No physical claim | GraphQL docs + dossier non-claims | Static gate |

## Automated evidence

```bash
python3 tests/infrastructure/verify-host-02-commissioning-contract.py

cd services/station-service
./mvnw -Dtest=CommissioningCaseServiceTests,CommissioningGraphQlControllerTests,CommissioningCaseMigrationTests test
```

## Coordination

- `#368` closed as duplicate of Worker B `#367` (OPS-06); Worker A does not continue OPS-06.
- Skips DRV-08 (Worker B), AUTH-02 (Worker C), CORE-05 (no catalogue cell).
- Avoids other open residual PRs.
- Catalogue HOST-02 is commissioning (not ADM-05 settlement export / HOST-01 finance).

## Explicit non-claims

- Physical installation / regulatory approval / CEB/LECO/PUCSL sign-off
- Host finance/settlement release (HOST-01)
- Closure of #39 / #64
- `CommercialActivationGate` (remains unwired; gates DISABLED)
