# VG-208 — AUTH-01 token-aware idempotency and revocation

- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10), [#64](https://github.com/Suthankan1/voltgrid/issues/64), AUTH-01 [#22](https://github.com/Suthankan1/voltgrid/issues/22) (do not reopen #10/#22)
- **Closes residual from** [04-transaction-event-correlation.md](04-transaction-event-correlation.md) / dossier 08 auth revoke cell

## Change

- Idempotent `RequestStartTransaction` **safe-backfills** a null/blank `token_fingerprint` from the replay token, then enforces fingerprint equality for later conflicts.
- Live WebSocket evidence that `INACTIVE_TOKEN` rejects before any `RequestStartTransaction` CALL.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=StationCommandAuth01TokenIdempotencyIntegrationTests,OcppWebSocketSimulatorAuth01RevocationIntegrationTests,StationCommandDispatchRecoveryIntegrationTests test
```

| Cell | Status |
| --- | --- |
| Null fingerprint backfill then conflict | PASSED |
| Same key+token single command | PASSED |
| Live WS INACTIVE_TOKEN before CALL | PASSED |
| Live WS revoke-on-retry after recoverable failed send (no CALL) | PASSED |
| Existing revoke-before-retry / unknown-token fixtures | PASSED (recovery suite) |

Tip-refreshed companion matrix (includes late Accepted after auth-revoke): [20-simulator-auth-revoke-retry-matrix.md](20-simulator-auth-revoke-retry-matrix.md).

## Not claimed

- Full AUTH-01 offline local-list / hardware RFID matrix.
- Closure of #10 / #22 / #64.
