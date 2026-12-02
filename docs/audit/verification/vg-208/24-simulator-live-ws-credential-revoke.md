# VG-208 / VG-202 — Live WS mid-session station credential revoke

Dated 2026-12-02 (Asia/Colombo). Refs [#4](https://github.com/Suthankan1/voltgrid/issues/4), [#10](https://github.com/Suthankan1/voltgrid/issues/10), and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #4 / #10).

Production already fences open sockets on revoke (`StationCredentialService.fenceAfterCommit` → `OcppSessionFencer.terminateSession`) and rejects subsequent frames when `isCredentialActive` is false. This cell adds a **live OCPP WebSocket** proof.

## Evidence

| Criterion | Result |
|---|---|
| Authenticated WS connect (`auth-required=true` + Basic) | PASSED |
| Heartbeat accepted before revoke | PASSED |
| `revokeCredential` → session `POLICY_VIOLATION` (`Credential revoked`) | PASSED |
| Session map cleared / `sendCall` false | PASSED |
| `CREDENTIAL_REVOKED` audit retained | PASSED |

```bash
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorCredentialRevokeIntegrationTests test
```

## Not claimed

- Peer-instance revoke fencing across dual Spring contexts
- Closure of #4 / #10 / #64
- Freeze attestation
