# VG-203 Kafka TLS wire fixture

Dated 2026-12-01 (Asia/Colombo). Tracks residual authenticated-Kafka transport acceptance for [#5](https://github.com/Suthankan1/voltgrid/issues/5) without reopening the closed issue (Refs only).

## Scope

Local Apache Kafka 4.2.1 broker with an SSL-only external listener, PKCS12 keystore from a generated localhost leaf, and Kafka AdminClient matrix:

| Case | Result |
| --- | --- |
| Trusted truststore + `security.protocol=SSL` | `describeCluster` returns broker nodes |
| Plaintext client to SSL listener | Connection/authentication failure |
| Untrusted truststore | `SslAuthenticationException` / handshake failure |
| `ProductionSecurityConfiguration.isSecureKafkaProtocol` | `SSL` accepted; `PLAINTEXT` rejected |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=KafkaTlsIntegrationTests test
# Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
```

SHA recorded at PR open. No AWS MSK, paid broker, or production transport claim.

## Not claimed

- Certificate expiry/rotation live drills
- Mutual TLS (`ssl.client.auth=required`) and SASL_SSL credential rotation
- Deployed datasource/Kafka reachability and reverse-proxy end-to-end WSS
- Closure of #5
