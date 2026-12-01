# VG-203 gRPC certificate expiry and dual-trust rotation

Dated 2026-12-01 (Asia/Colombo). Residual transport lifecycle evidence for [#5](https://github.com/Suthankan1/voltgrid/issues/5) (Refs only; do not reopen). Complements PostgreSQL (`05-…`) and Kafka (`06-…`) lifecycle dossiers.

## Scope

Authorization gRPC TLS matrix beyond trusted/plaintext/untrusted CA in `AuthorizationGrpcTlsIntegrationTests`:

| Case | Result |
| --- | --- |
| CA-signed leaf with `notAfter` in the past; client trusts the CA | Handshake rejected (`Status.UNAVAILABLE`) |
| Dual-trust (retired + current self-signed) while server serves current leaf | `authorize` succeeds |
| Retired-only trust while server serves current leaf | Handshake rejected (`Status.UNAVAILABLE`) |
| Plaintext client against TLS-only server | No plaintext fallback (`UNAVAILABLE` / `INTERNAL`) |

Expired self-signed trust anchors are intentionally not used as the negative cell: PKIX does not date-check trust anchors, so the expiry fixture uses a valid CA plus an expired CA-signed leaf.

## Evidence

```bash
cd services/authorization-service
./mvnw -Dtest=GrpcTlsCertificateLifecycleIntegrationTests test
# Tests run: 3, Failures: 0, Errors: 0, Skipped: 0
```

No AWS apply, ACM issuance, paid CA, or production rotation claim.

## Not claimed

- Live service zero-downtime cutover / CRL-OCSP emergency revocation drills
- Closure of #5 / #64
