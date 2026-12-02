# VG-208 — Live OCPP simulator malformed / oversize / invalid CALL frames

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `d3c11be8bb934d2fa8637d1d7f035dd0f9a504ff` (`d3c11be8` on `main`) |


- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #10)
- **Base**: main after `#320` (`88dced17`)
- **Hardening**: `voltgrid.ocpp.max-text-message-bytes` (default 65536; tests use 2048) enforced in `OcppWebSocketHandler` before JSON parse (no ServletServerContainer bean — that breaks MOCK web test contexts)

## Coverage

| Cell | Evidence | Status |
| --- | --- | --- |
| Malformed JSON → session close `BAD_DATA`, no commands created | `malformedJsonClosesSessionWithoutCreatingCommands` | PASSED |
| Invalid OCPP frame (short array) → session close `BAD_DATA` | `invalidOcppFrameClosesSessionWithoutCreatingCommands` | PASSED |
| Schema `FormatViolation` CALLERROR keeps session; Heartbeat still works | `formatViolationCallErrorKeepsSessionOpen` | PASSED |
| Oversized text (> configured limit) closes session; no commands created | `oversizeTextMessageClosesSessionWithoutCreatingCommands` | PASSED |
| Empty text frame closes session; no commands created | `emptyTextMessageClosesSessionWithoutCreatingCommands` | PASSED |
| Invalid messageTypeId (not 2/3/4) → `BAD_DATA` close | `invalidMessageTypeIdClosesSessionWithoutCreatingCommands` | PASSED |
| Non-string messageId → `BAD_DATA` close | `nonStringMessageIdClosesSessionWithoutCreatingCommands` | PASSED |
| CALL missing payload object → `BAD_DATA` close | `callMissingPayloadClosesSessionWithoutCreatingCommands` | PASSED |
| Unknown action → `NotImplemented` CALLERROR; session stays open | `unknownActionCallErrorKeepsSessionOpen` | PASSED |

CI hardening (post-flake): close wait polls until the client session reports `!isOpen` after `afterConnectionClosed`, and oversize/empty send tolerates `IOException`/`IllegalStateException` when the container closes mid-write under shard load. Assertion remains: session closed (or CALLERROR for known soft errors), no commands created, accepted close codes only.

```bash
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorMalformedOversizeIntegrationTests test
# Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
```

## Coordination

- Avoids `#308` OPS-01 UI, `#314` revoke-on-retry, `#315` VG-205 pages, `#316` stop→OBSERVED, `#317` freeze attestation, `#318` ACM/MSK posture.

## Not claimed

- Physical hardware frame rejection.
- Closure of #10 / #64.
