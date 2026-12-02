# PAY-06 — refunds tip regression (DISABLED; no live refunds/payouts)

Dated 2026-12-02 (Asia/Colombo). Refs [#25](https://github.com/Suthankan1/voltgrid/issues/25) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #25).

Original cells [01-…](01-refund-reconciliation-foundation.md) and [02-…](02-refund-graphql-surface.md). Re-verifies local ISSUED-receipt refunds on tip with **gates DISABLED**: `ProviderPayoutStatus.DISABLED`, `fundsTransferred=false`, no real provider payouts. `CommercialActivationGate` unwired.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `8082ade4a9483377ab5412bda52106b2b507d610` (`8082ade4` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema default payout DISABLED | Flyway `V32` `provider_payout_status` default + CHECK | Migration tests + static gate |
| Service always DISABLED payout | `RefundRequestService.providerPayoutStatus()` | Unit tests |
| GraphQL status gate | `RefundProviderStatusView.current` | Static gate |
| `fundsTransferred` false while DISABLED | `RefundRequestView.from` | Static gate |
| Local refund ≠ funds move | APPROVED_LOCAL + DISABLED payout | GraphQL tests |

## Automated evidence

```bash
python3 tests/infrastructure/verify-pay-06-refunds-contract.py

cd services/station-service
./mvnw -Dtest=RefundRequestServiceTests,RefundGraphQlControllerTests,RefundReconciliationMigrationTests test
```

## Coordination

- Avoids open `#308` `#319` `#321` `#322` `#324` `#327` `#334` `#337`–`#343` `#346` `#347` `#349`–`#358` (incl. `#354`–`#356`).
- Avoids Worker B PAY-02 `#354` / PAY-05 `#358` / ADM-03 `#350` and Worker C FLT / INT-03 `#355` / DRV-06 `#356`.
- Does not enable licensed gateway capture/payout or chargeback workflows.

## Explicit non-claims

- Licensed provider capture/payout or signed production webhooks
- Finance UI / chargeback end-to-end
- Closure of #25 / #64
- `CommercialActivationGate` (remains unwired; gates DISABLED)
