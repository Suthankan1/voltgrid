# VG-203 PostgreSQL certificate expiry and dual-trust rotation

Dated 2026-12-01 (Asia/Colombo). Residual transport lifecycle evidence for [#5](https://github.com/Suthankan1/voltgrid/issues/5) (Refs only; do not reopen).

## Scope

PostgreSQL 18.6 `sslmode=verify-full` wire matrix beyond the baseline trusted/wrong-host/plaintext/untrusted cases:

| Case | Result |
| --- | --- |
| CA-signed leaf with `notAfter` in the past | JDBC connection rejected (`SQLException` / SSL) |
| Dual-trust PEM (retired + current self-signed) while server serves current leaf | Encrypted session succeeds (`pg_stat_ssl.ssl = true`) |
| Retired-only trust while server serves current leaf | JDBC connection rejected (`SQLException` / SSL) |

Expired self-signed trust anchors are intentionally not used as the negative cell: PKIX does not date-check trust anchors, so the expiry fixture uses a valid CA plus an expired CA-signed leaf.

## Evidence

```bash
cd services/authorization-service
./mvnw -Dtest=PostgresTlsCertificateLifecycleIntegrationTests clean test
# Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
```

No AWS apply, ACM issuance, paid CA, or production rotation claim.

## Not claimed

- Live service zero-downtime cutover / CRL-OCSP emergency revocation drills
- Kafka/gRPC certificate expiry cells (Kafka TLS trust matrix is covered separately)
- Closure of #5
