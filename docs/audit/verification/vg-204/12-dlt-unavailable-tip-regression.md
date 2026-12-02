# VG-204 DLT-unavailable + tenant receipt integrity — tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#6](https://github.com/Suthankan1/voltgrid/issues/6) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #6; #6 is closed).

Original cell [#188](https://github.com/Suthankan1/voltgrid/pull/188) / [11-…](11-dlt-unavailable-and-tenant-receipt-integrity.md). This residual re-verifies the fail-closed DLT + cross-tenant receipt rollback contract on current `main` after the GraphQL/residual wave, and adds a static Mac gate so `FailIfSendResultIsError` / non-retryable cross-tenant routing cannot silently regress.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `104d7b7935d234807138ad03e36381dfcceaf393` (`#318` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| DLT publish failure fails closed | `DeadLetterPublishingRecoverer.setFailIfSendResultIsError(true)` | `StationStatusDeadLetterUnavailableE2EIntegrationTests` |
| Poison recovers then trailing valid projects | DLT recover path | `StationStatusDeadLetterRecoveryE2EIntegrationTests` |
| Cross-tenant update rolls back receipt | Handler throws non-retryable `IllegalArgumentException` (`cross-tenant`) | Handler IT + `StationStatusTenantReceiptIntegrityE2EIntegrationTests` |
| IllegalArgumentException not retried | `DefaultErrorHandler.addNotRetryableExceptions(IllegalArgumentException.class)` | `KafkaConsumerErrorConfiguration` |

## Automated evidence

```bash
cd services/operations-service
./mvnw -Dtest=ProjectingStationStatusChangedHandlerIntegrationTests#shouldRejectCrossTenantUpdateWithoutCommittingReceipt,StationStatusDeadLetterUnavailableE2EIntegrationTests,StationStatusTenantReceiptIntegrityE2EIntegrationTests,StationStatusDeadLetterRecoveryE2EIntegrationTests test

python3 tests/infrastructure/verify-vg204-dlt-receipt-integrity-contract.py
```

## Not claimed

- Broader poison/DLT load campaigns under production traffic
- Closure of #6 / #64
- OPS-01 UI (`#308`), VG-208 live-WS lanes (`#314`/`#316`), freeze attestation (`#317`), open `#315`/`#318`
