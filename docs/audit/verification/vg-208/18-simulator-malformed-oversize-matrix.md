# VG-208 — Live OCPP simulator malformed / oversize frames

- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #10)
- **Base**: main after #195 (`acdc3d2`)
- **Hardening**: `voltgrid.ocpp.max-text-message-bytes` (default 65536) enforced in `OcppWebSocketHandler` before JSON parse (no ServletServerContainer bean — that breaks MOCK web test contexts)

## Coverage

| Cell | Evidence | Status |
| --- | --- | --- |
| Malformed JSON → session close `BAD_DATA`, no commands created | `malformedJsonClosesSessionWithoutCreatingCommands` | PASSED |
| Invalid OCPP frame → session close `BAD_DATA`, no commands created | `invalidOcppFrameClosesSessionWithoutCreatingCommands` | PASSED |
| Schema `FormatViolation` CALLERROR keeps session; Heartbeat still works | `formatViolationCallErrorKeepsSessionOpen` | PASSED |
| Oversized text (> configured limit) closes session; no commands created | `oversizeTextMessageClosesSessionWithoutCreatingCommands` | PASSED |

CI hardening (post-flake): close wait polls until the client session reports `!isOpen` after `afterConnectionClosed`, and oversize send tolerates `IOException`/`IllegalStateException` when the container closes mid-write under shard load. Assertion remains: session closed, no commands created, accepted close codes only.

```bash
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorMalformedOversizeIntegrationTests test
# Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
```

## Not claimed

- Physical hardware frame rejection.
- Closure of #10 / #64.
