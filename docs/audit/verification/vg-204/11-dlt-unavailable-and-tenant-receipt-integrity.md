# VG-204 consumer DLT-unavailable and tenant receipt integrity

Evidence for VOL-72 residual under closed milestone [#6](https://github.com/Suthankan1/voltgrid/issues/6) / master [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Gaps closed

| Gap | Delivery |
|---|---|
| DLT unavailable / DLT publish failure | `StationStatusDeadLetterUnavailableE2EIntegrationTests` — with `DeadLetterPublishingRecoverer.setFailIfSendResultIsError(true)`, synthetic DLT send failure blocks the partition (no silent drop, no receipt); after DLT recovers, poison lands on DLT and the trailing valid event projects once |
| Tenant-preserving projection + receipt integrity | Handler throws non-retryable `IllegalArgumentException` on cross-tenant update so the receipt insert rolls back; foreign event routes to DLT. Covered by `ProjectingStationStatusChangedHandlerIntegrationTests.shouldRejectCrossTenantUpdateWithoutCommittingReceipt` and `StationStatusTenantReceiptIntegrityE2EIntegrationTests` |

## Classification

| Item | Status |
|---|---|
| Consumer DLT publish failure / unavailable | production-engineering complete (this slice) |
| Cross-tenant projection preservation | production-engineering complete (this slice) |
| Receipt not committed for rejected foreign events | production-engineering complete (this slice) |
| Same-tenant replay after foreign rejection | production-engineering complete (this slice) |

## Commands

```bash
cd services/operations-service
./mvnw -Dtest=ProjectingStationStatusChangedHandlerIntegrationTests,StationStatusDeadLetterUnavailableE2EIntegrationTests,StationStatusTenantReceiptIntegrityE2EIntegrationTests test
```

## Tip follow-up

Post–residual-wave tip regression + static contract gate: [12-dlt-unavailable-tip-regression.md](12-dlt-unavailable-tip-regression.md).

Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6), [#64](https://github.com/Suthankan1/voltgrid/issues/64).
