# VG-203 Kafka certificate expiry and dual-trust rotation

Dated 2026-12-01 (Asia/Colombo). Residual transport lifecycle evidence for [#5](https://github.com/Suthankan1/voltgrid/issues/5) (Refs only; do not reopen). Complements PostgreSQL lifecycle in `05-certificate-expiry-and-rotation.md`.

## Scope

Kafka SSL AdminClient matrix beyond trusted/plaintext/untrusted CA:

| Case | Result |
| --- | --- |
| CA-signed leaf with `notAfter` in the past; truststore holds the CA | SSL handshake rejected (`SslAuthenticationException` / certificate expired) |
| Dual-trust PKCS12 (retired + current self-signed) while broker serves current leaf | `describeCluster` succeeds |
| Retired-only trust while broker serves current leaf | SSL handshake rejected |

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=KafkaTlsCertificateLifecycleIntegrationTests test
# Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
```

No AWS apply, ACM issuance, paid CA, MSK, or production rotation claim.

## Not claimed

- Live broker zero-downtime cutover / CRL-OCSP emergency revocation drills
- gRPC certificate expiry cells
- Closure of #5
