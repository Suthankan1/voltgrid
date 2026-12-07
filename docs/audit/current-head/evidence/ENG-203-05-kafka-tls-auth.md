# ENG-203-05 — Verify Kafka TLS/authentication

| Field | Value |
| --- | --- |
| Task | `ENG-203-05` / #597 |
| Parent | #5 (VG-203) |
| Tested SHA | `8ba3e2863e2c04d52df58dca6a98143329b40857` (signed; Codex P2 strengthenings) |
| Candidate base | `1b92df7aeab22d2358516cef0df7e2be919dbef9` (`origin/main` after #1206) |
| Credit | ADR 0011; VG-203 `04-kafka-tls-wire.md` / `06-kafka-certificate-expiry-and-rotation.md`; `KafkaTlsIntegrationTests`; `OutboxInfrastructureOutageRecoveryIntegrationTests` (plaintext outbox complement) |

## Acceptance mapping

| Criterion | Disposition |
| --- | --- |
| Broker identity | Trusted PKCS12 truststore + `security.protocol=SSL` → `describeCluster` returns nodes (`KafkaTlsIntegrationTests`) |
| Client auth (mTLS) | Broker `ssl.client.auth=required`; allowed CA-signed client succeeds; missing client keystore and foreign-CA client fail handshake (`KafkaTlsAuthenticationMatrixIntegrationTests`) |
| Certificate rotation | Dual-trust PKCS12 accepts current leaf; retired-only rejects (`KafkaTlsCertificateLifecycleIntegrationTests`) |
| Unauthorized topic access | Denied principal authenticates (cluster describe ACL only), then `describeTopics` fails with `TopicAuthorizationException`; allowed principal retains topic access |
| Outage recovery | One SSL `AdminClient` succeeds, fails while broker paused, then recovers after unpause on the same client; Spring outbox pause/unpause remains covered by `OutboxInfrastructureOutageRecoveryIntegrationTests` |
| Expired leaf (toolchain) | CA-signed leaf via `openssl ca -startdate/-enddate` (OpenSSL 3.0.13 / `B-OPENSSL-TLS` compatible) → handshake rejected |
| Prod protocol guard | `ProductionSecurityConfiguration` accepts only `SSL` / `SASL_SSL` |

## Commands

```sh
cd services/station-service
./mvnw -Dtest=KafkaTlsIntegrationTests,KafkaTlsCertificateLifecycleIntegrationTests,KafkaTlsAuthenticationMatrixIntegrationTests,ProductionSecurityConfigurationTests test
# → KafkaTlsIntegrationTests 1/0/0
# → KafkaTlsCertificateLifecycleIntegrationTests 2/0/0
# → KafkaTlsAuthenticationMatrixIntegrationTests 2/0/0
# → ProductionSecurityConfigurationTests 10/0/0
# → combined 15/0/0
```

Artifacts: `/opt/cursor/artifacts/eng-203-05-kafka-tls.log`, `eng-203-05-kafka-tls-summary.txt`

## Changes in this delivery

- `KafkaTlsCertificateLifecycleIntegrationTests` — expired leaf generation via `openssl ca -startdate/-enddate`
- `KafkaTlsAuthenticationMatrixIntegrationTests` — mTLS, ACL unauthorized topic, TLS broker outage recovery
- Station CI shard weight for the new matrix class
- Evidence document

## Limitations

- Local Apache Kafka 4.2.1 Testcontainers fixture only; no AWS MSK/ACM or paid broker claim.
- Fixture keeps plaintext CONTROLLER/INTERNAL listeners and privileges `User:ANONYMOUS` for KRaft self-registration; EXTERNAL SSL clients remain mTLS + ACL gated.
- SASL_SSL credential rotation and live ECS Kafka SSL inject remain owner-infra / follow-on.
- Tracker ledger deferred (exclusive writer).
- Independent human review still required.
