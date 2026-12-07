# ENG-203-04 — Verify gRPC TLS identity

| Field | Value |
| --- | --- |
| Task | `ENG-203-04` / #596 |
| Parent | #5 (VG-203) |
| Tested SHA | `15e5c4640412f6ad5a65225ef433405afdfa270c` (signed) |
| Candidate base | `88a857e7ea1fd885ec6ddfae7b48c8e26a848ebb` (`origin/main` after #1205) |
| Credit | ADR 0011; VG-203 `02-…` / `07-grpc-certificate-expiry-and-rotation.md`; `AuthorizationGrpcTlsIntegrationTests`; `ServiceAuthenticationInterceptor` |

## Acceptance mapping

| Criterion | Disposition |
| --- | --- |
| Trusted service identity | TLS client trusting server leaf + valid `X-Service-Key` → authorize ACCEPTED (`AuthorizationGrpcTlsIntegrationTests`) |
| Wrong CA | Client truststore with unrelated self-signed cert → `UNAVAILABLE` handshake failure |
| Expired certificate | CA-signed leaf dated via `openssl ca -startdate/-enddate` (OpenSSL 3.0.13-compatible) → `UNAVAILABLE` (`GrpcTlsCertificateLifecycleIntegrationTests`) |
| Plaintext | `usePlaintext()` client against TLS-only Netty server → `UNAVAILABLE`/`INTERNAL` (no fallback) |
| Unauthorized client | Missing or invalid service key → `UNAUTHENTICATED` |
| Dual-trust rotation cell | Retired+current trust accepts current leaf; retired-only rejects (`GrpcTlsCertificateLifecycleIntegrationTests`) |

## Commands

```sh
cd services/authorization-service
./mvnw -Dtest=AuthorizationGrpcTlsIntegrationTests,GrpcTlsCertificateLifecycleIntegrationTests,ProductionSecurityConfigurationTests test
# → AuthorizationGrpcTlsIntegrationTests 5/0/0
# → GrpcTlsCertificateLifecycleIntegrationTests 3/0/0
# → ProductionSecurityConfigurationTests 6/0/0
# → combined 14/0/0
```

Artifacts: `/opt/cursor/artifacts/eng-203-04-grpc-tls.log`, `eng-203-04-grpc-tls-baseline.log`

## Changes in this delivery

- `GrpcTlsCertificateLifecycleIntegrationTests` — expired leaf generation via `openssl ca -startdate/-enddate` (B-OPENSSL-TLS)
- Evidence document

## Limitations

- Local Netty fixture, not live ECS/mTLS cutover or ACM-managed service certs.
- Kafka/PostgreSQL/OCPP matrices remain ENG-203-03/05/06 (HTTP covered in ENG-203-02).
- Tracker ledger deferred (exclusive writer).
- Independent human review still required.
