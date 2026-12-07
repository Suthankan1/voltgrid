# ENG-203-03 — Verify OCPP WSS identity

| Field | Value |
| --- | --- |
| Task | `ENG-203-03` / #594 |
| Parent | #5 (VG-203) |
| Tested SHA | `2bddb3c1091e84f389cfb18398f77182862efb8c` (signed) |
| Candidate base | `c73b55d6f536f060ba5055d888029d538761df51` (`origin/main` after #1203/#1204) |
| Credit | ADR 0011; VG-203 `03-ocpp-proxy-trust.md`; ENG-202-10 device credential lifecycle; `OcppHandshakeInterceptor*` + live WS revoke IT |

## Acceptance mapping

| Criterion | Disposition |
| --- | --- |
| Authenticated station handshake | Basic auth username must match path `stationId`; password verified for that station (`OcppHandshakeInterceptorCredentialTests` / AuthTests) |
| Certificate/credential binding | Profile 2: PBKDF2 Basic over WSS/secure transport; path↔credential binding; wrong-station credentials rejected before authenticate |
| Rotation | Mid-session `rotateCredential` fences live WS (`Credential rotated`); old secret reconnect denied; new secret reconnect succeeds (`OcppWebSocketSimulatorCredentialRotateIntegrationTests`) |
| Revoked-device rejection | Mid-session revoke closes WS (`Credential revoked`); dispatch blocked (`OcppWebSocketSimulatorCredentialRevokeIntegrationTests`); service-level revoke/rotate hard-cut (`StationCredentialServiceTests`) |
| Secure transport | Plaintext `http`/`ws` rejected when `require-secure-transport=true`; trusted-proxy CIDR forwarding (`OcppHandshakeTransportSecurityTests`) |

## Commands

```sh
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorCredentialRotateIntegrationTests,OcppWebSocketSimulatorCredentialRevokeIntegrationTests,OcppHandshakeInterceptorCredentialTests,OcppHandshakeInterceptorAuthTests,OcppHandshakeTransportSecurityTests,StationCredentialServiceTests test
# → Rotate IT 1/0/0
# → Revoke IT 1/0/0
# → Handshake credential 6/0/0
# → Handshake auth 3/0/0
# → Transport security 11/0/0
# → StationCredentialServiceTests 13/0/0
# → combined 35/0/0
```

Artifacts: `/opt/cursor/artifacts/eng-203-03-ocpp-wss.log`, `eng-203-03-rotate-it.log`

## Changes in this delivery

- `OcppWebSocketSimulatorCredentialRotateIntegrationTests` — live WS rotate fence + old/new secret reconnect matrix (fills ENG-202-10 noted gap)
- Evidence document

## Limitations

- Local Spring Boot WS uses `require-secure-transport=false` for the simulator ITs (transport cells covered separately with mocks); live ALB WSS/ACM cutover remains OPEN (VG-203 `08`/`09`).
- Profile 3 client-cert mTLS is architecture-only (ADR 0011); not claimed.
- Tracker ledger deferred (exclusive writer).
- Independent human review still required.
