# VG-208 — Live OCPP simulator Accepted → OBSERVED

- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #10)
- **Base**: main after `#312` (`f5465836`); complements fixture `StationCommandLifecycleIntegrationTests` and dossier 04 / 07
- **Complements**: #193 live-WS meter RFC3339; #192 live-WS auth/OOO; #199 start Accepted→OBSERVED

## Coverage

| Cell | Evidence | Status |
| --- | --- | --- |
| Accepted CALLRESULT over live WS stays `ACCEPTED` with null `observedAt` | `acceptedCallResultIsNotObservedUntilMatchingTransactionEvent` | PASSED |
| Matching `TransactionEvent(Started)` + `remoteStartId` → `OBSERVED` | same | PASSED |
| Unmatched `remoteStartId` TransactionEvent leaves command `ACCEPTED` | `unmatchedRemoteStartIdTransactionEventDoesNotObserve` | PASSED |
| `RequestStop` Accepted CALLRESULT stays `ACCEPTED` (not charging/Ended) | `stopAcceptedCallResultIsNotObservedUntilMatchingEndedTransactionEvent` | PASSED |
| Matching `TransactionEvent(Ended)` + `transactionId` → stop `OBSERVED` | same | PASSED |
| Foreign `transactionId` Ended leaves stop `ACCEPTED` | `unmatchedTransactionIdEndedEventDoesNotObserveStop` | PASSED |

```bash
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorObservedLifecycleIntegrationTests test
# Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
```

## Not claimed

- Live-WS auth revoke-on-retry before CALL (Worker A lane).
- Closure of #10 / #64.
- Physical hardware acceptance.
