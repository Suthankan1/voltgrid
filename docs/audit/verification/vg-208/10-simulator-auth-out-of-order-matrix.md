# VG-208 — Live OCPP simulator auth reject + out-of-order matrix

- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #10)
- **Base**: main after #190 (`6d2bdca`); complements #191 AuthorizationClient fail-closed
- **Complements**: #122 accepted/rejected/duplicate simulator; dossier 08 timeout/UNCERTAIN

## Coverage

| Cell | Evidence | Status |
| --- | --- | --- |
| AuthorizationClient reject before wire send (live WS connected) | `authorizationRejectPreventsOutboundCallOverLiveWebSocket` | PASSED |
| Late Accepted after Rejected CALLRESULT ignored | `lateAcceptedAfterRejectedCallResultIsIgnoredOverLiveWebSocket` | PASSED |
| Out-of-order Ended TransactionEvent before Started keeps session open | `outOfOrderEndedBeforeStartedTransactionEventKeepsSessionOpen` | PASSED |

```bash
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorAuthOutOfOrderIntegrationTests test
# Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
```

## Not claimed

- Meter RFC3339 precision on live WS (fixture coverage remains in `StationMeterValueIntegrationTests`).
- Multi-process dispatch ownership / crash-window dual-context.
- Physical hardware acceptance or #10 / #64 closure.
