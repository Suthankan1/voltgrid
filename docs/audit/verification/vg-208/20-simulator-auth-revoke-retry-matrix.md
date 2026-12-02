# VG-208 — Live WS auth revoke-on-retry before CALL

- **Refs**: [#64](https://github.com/Suthankan1/voltgrid/issues/64), [#10](https://github.com/Suthankan1/voltgrid/issues/10) only (non-closing; do not reopen #10)
- **Main tip at evidence**: `f5465836` (`f5465836f164651fd71b4a228fa1c3c845df12ac`) — post `#311`/`#312`
- **When**: 2026-12-02 10:15 Asia/Colombo (2026-12-02T04:45Z UTC)
- **Companion to**: [10-simulator-auth-out-of-order-matrix.md](10-simulator-auth-out-of-order-matrix.md) (#192 reject cell) and [16-auth01-token-idempotency-revocation.md](16-auth01-token-idempotency-revocation.md)

Completes the post-GraphQL drain stack item **VG-208 §1 — Live-WS auth revoke-on-retry before CALL** (dossier-08 companion). Core revoke-on-retry landed earlier (`#198`/`#209`); this tip re-proves the matrix and adds the optional **late Accepted after auth-revoke REJECTED** cell.

## Cells

| Cell | Result |
| --- | --- |
| First-shot `INACTIVE_TOKEN` rejects before any `RequestStartTransaction` CALL | **Pass** |
| ALLOWED on first attempt → recoverable failed send → `INACTIVE_TOKEN` on `recoverNext` → no CALL, command `REJECTED`, sealed payload empty, no raw RFID in response | **Pass** |
| Spurious Accepted CALLRESULT after auth-revoke `REJECTED` ignored (status stays `REJECTED`) | **Pass** |
| Session remains open across cells | **Pass** |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorAuth01RevocationIntegrationTests test
# Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
```

Class: `com.voltgrid.station.api.ocpp.OcppWebSocketSimulatorAuth01RevocationIntegrationTests`

| Method | Covers |
| --- | --- |
| `inactiveTokenRejectsBeforeLiveWebSocketCall` | First-shot revoke before CALL |
| `revokedTokenOnRetryDoesNotSendLiveWebSocketCall` | Revoke-on-retry after recoverable failed send |
| `lateAcceptedAfterAuthRevokeRejectIsIgnoredOverLiveWebSocket` | Late Accepted ignored after auth-revoke reject |

Invariant exercised: `StationCommandDispatchRelay` re-authorizes before every send/retry so a revoked token is never transmitted on the live `OcppWebSocketHandler` path.

## Not claimed

- Physical / RFID-on-hardware acceptance
- Exactly-once wire delivery
- Closure of #10 / #64
- Production activation / live gates ENABLED
