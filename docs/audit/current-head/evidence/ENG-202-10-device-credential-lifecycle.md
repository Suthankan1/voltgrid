# ENG-202-10 — Device credential lifecycle

| Field | Value |
| --- | --- |
| Task | `ENG-202-10` / #587 |
| Parent | #4 |
| Tested SHA | `5c78354834653d6be2e3b8557299a2711f2e3d18` (signed) |
| Candidate base | `7809cff0fe9413446d93f0ca8fcad63af152d75c` |
| Credit | ADR 0005 / VG-202 `04-device-credentials-and-ocpp-security.md`; AUTH-01 token fingerprints (separate plane) |

## Acceptance mapping

| Criterion | Implementation | Evidence |
| --- | --- | --- |
| Enrollment | `provisionCredential` / `provisionGeneratedCredential` → ACTIVE salted hash + `CREDENTIAL_PROVISIONED` audit | `StationCredentialServiceTests.shouldProvision…`; GraphQL `provisionStationCredential` in `StationJwtHttpAcceptanceTests` |
| Station binding | OCPP Basic auth username must match path `stationId`; password checked for that station only | `OcppHandshakeInterceptorCredentialTests` |
| Hashing | PBKDF2-HMAC-SHA256 (`pbkdf2-v2:210000:…`); legacy `pbkdf2:` transparently upgraded; constant-time verify | `StationCredentialServiceTests` provision/validate/upgrade |
| Fingerprinting | Device passwords are hashed (never stored raw). RFID/charging-token fingerprints are AUTH-01 (`TokenFingerprintService`) — see ENG-202-11 for key lifecycle | Auth token lifecycle suites (out of OCPP Basic auth path) |
| Expiry | `isActiveBasicCredential` requires `expiresAt == null \|\| expiresAt.isAfter(now)` | New `shouldRejectExpiredActiveCredentialEvenWithCorrectPassword` |
| Rotation | Prior ACTIVE → `ROTATED`; new ACTIVE hash; session fence `"Credential rotated"`; old password hard-cut (no ADR grace window) | `shouldRotateCredential…` (old secret denied); JWT rotate mutation |
| Revocation | All station credentials → `REVOKED` + audit; live WS closed (`POLICY_VIOLATION` / reason contains Credential revoked); reconnect with old password denied | `shouldRevokeAll…`; `OcppWebSocketSimulatorCredentialRevokeIntegrationTests` |
| Reconnect | Fence after rotate/revoke forces reconnect; handshake re-validates ACTIVE non-expired hash | Revoke IT + handshake credential tests; connection fencing suites |

## Commands

```sh
cd services/station-service
./mvnw -Dtest=StationCredentialServiceTests,OcppHandshakeInterceptorCredentialTests,OcppHandshakeInterceptorAuthTests,OcppWebSocketSimulatorCredentialRevokeIntegrationTests,StationCredentialOptimisticLockIntegrationTests test
# → StationCredentialServiceTests 13/0/0 (incl. expiry + post-rotate hard cut)
# → OcppHandshakeInterceptorCredentialTests 6/0/0
# → OcppHandshakeInterceptorAuthTests 3/0/0
# → OcppWebSocketSimulatorCredentialRevokeIntegrationTests 1/0/0
# → StationCredentialOptimisticLockIntegrationTests 1/0/0
```

Artifact: `/opt/cursor/artifacts/eng-202-10-credentials.log`

## Changes in this delivery

- `StationCredentialServiceTests` — expired ACTIVE credential rejection
- Evidence document

## Limitations

- ADR 0005 “bounded ROTATED grace window” is not implemented; rotation is a hard cut (documented intentional current behavior).
- No dedicated live WebSocket IT for rotate-then-reconnect-with-new-secret (revoke mid-session IT covers fencing; handshake suites cover re-auth).
- Charging-token fingerprint key rotation is ENG-202-11.
- Full Station Maven suite not re-run in this slice.
- Tracker ledger deferred (exclusive writer).
