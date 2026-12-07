# ENG-203-02 — Verify HTTP/TLS trust chain

| Field | Value |
| --- | --- |
| Task | `ENG-203-02` / #593 |
| Parent | #5 (VG-203) |
| Tested SHA | `caadba6f5738f4c1442365ba096530a791b6a8f4` (signed) |
| Candidate base | `741b8599ea00acfc4bc93eb2e850e4c1534b8fa9` (`origin/main` after #1202) |
| Credit | ADR 0011; Operations `ProductionSecurityConfiguration` HTTPS URL guards; VG-203 `02-transport-encryption-and-network-boundaries.md`; ENG-203-01 inventory (#1203) |

## Acceptance mapping

| Criterion | Disposition |
| --- | --- |
| Trusted CA/hostname success | `HttpTlsTrustChainIntegrationTests` HTTPS GET `/health` with CA-signed `DNS:localhost` leaf and matching trust store → HTTP 200 |
| Wrong CA rejection | Same listener rejected with `SSLHandshakeException` when client trusts a different CA |
| Wrong hostname rejection | Client to `https://127.0.0.1` against `DNS:localhost` leaf → `SSLHandshakeException` (no matching SAN IP) |
| Expiry rejection | Separate HTTPS listener presenting CA-signed leaf dated via `openssl ca -startdate/-enddate` (OpenSSL 3.0.13-compatible; avoids `x509 -not_before/-not_after`) → `SSLHandshakeException` |
| Plaintext rejection | `http://` client against the TLS port fails (`IOException`); prod bootstrap rejects `http://` station-access base URL |
| Trace parent criteria / record evidence | This document + focused Maven + existing ProductionSecurityConfigurationTests |

## Wire matrix (this tip)

| Case | Result |
| --- | --- |
| Trusted CA + hostname `localhost` | PASS (200 / `ok`) |
| Untrusted CA | PASS (handshake fail) |
| Hostname `127.0.0.1` vs `DNS:localhost` | PASS (handshake fail) |
| Expired CA-signed leaf | PASS (handshake fail) |
| Plaintext HTTP to TLS port | PASS (`IOException`) |
| Prod `voltgrid.station-access-base-url=http://…` | PASS (`IllegalStateException` via ProductionSecurityConfiguration) |

Edge ALB remains HTTPS-only on port 443 in current Terraform (no HTTP:80 listener); live ACM cutover stays OPEN per VG-203 `08`.

## Commands

```sh
cd services/operations-service
./mvnw -Dtest=HttpTlsTrustChainIntegrationTests,ProductionSecurityConfigurationTests test
# → HttpTlsTrustChainIntegrationTests 1/0/0
# → ProductionSecurityConfigurationTests 7/0/0
# → combined 8/0/0

python3 tests/infrastructure/verify-vg203-kafka-wss-effective-settings.py
# → OK (static contract; includes JDBC verify-full / WSS posture)
```

Artifacts: `/opt/cursor/artifacts/eng-203-02-http-tls-verbose.log`, `eng-203-02-vg203-static.log`

## Changes in this delivery

- `HttpTlsTrustChainIntegrationTests` — JDK `HttpsServer` + `HttpClient` wire matrix for HTTP/TLS trust chain
- Evidence document

## Limitations

- Fixture is local OpenSSL + JDK HTTPS, not live ALB/ACM or public IdP JWKS fetch against production CAs.
- gRPC / Kafka / PostgreSQL / OCPP WSS matrices remain ENG-203-03..06 (not duplicated here).
- Tracker ledger deferred (exclusive writer; ENG-203-01 still awaiting owner merge on #1203).
- Independent human review still required.
