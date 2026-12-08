# ENG-203-06 — Verify PostgreSQL hostname verification

| Field | Value |
| --- | --- |
| Task | `ENG-203-06` / #598 |
| Parent | #5 (VG-203) |
| Tested SHA | `047135da57578e8faf2332030be87e2af11247c9` (signed) |
| Candidate base | `ddb4ecfe8c076d9e4f84dd3a07192084c751c038` (`origin/main` after #1207) |
| Credit | ADR 0011; VG-203 `02-…` / `05-certificate-expiry-and-rotation.md`; `PostgresTlsIntegrationTests`; Terraform `postgres_ssl_mode=verify-full` |

## Acceptance mapping

| Criterion | Disposition |
| --- | --- |
| CA + hostname validation (`sslmode=verify-full`) | Trusted localhost leaf + matching truststore → encrypted session (`pg_stat_ssl.ssl=true`); prod guard accepts only `VERIFY_FULL` |
| Not merely encrypted transport | `sslmode=require` to `127.0.0.1` still encrypts; same endpoint with `verify-full` fails hostname check. Prod guard rejects `require` / `verify-ca` |
| Wrong hostname | `verify-full` to `127.0.0.1` against localhost SAN → `SQLException` containing `hostname` |
| Untrusted CA / plaintext / bad password | Rejected (`SSL` / `no encryption` / `28P01`) |
| Expired leaf | CA-signed leaf via `openssl ca -startdate/-enddate` (OpenSSL 3.0.13-compatible) → SSL rejection |
| Dual-trust rotation | Retired+current PEM accepts current leaf; retired-only rejects |

## Commands

```sh
cd services/authorization-service
./mvnw -Dtest=PostgresTlsIntegrationTests,PostgresTlsCertificateLifecycleIntegrationTests,ProductionSecurityConfigurationTests test
# → PostgresTlsIntegrationTests 1/0/0
# → PostgresTlsCertificateLifecycleIntegrationTests 2/0/0
# → ProductionSecurityConfigurationTests 6/0/0
# → combined 9/0/0
```

Artifacts: `/opt/cursor/artifacts/eng-203-06-postgres-tls.log`

## Changes in this delivery

- `PostgresTlsIntegrationTests` — encryption-only (`require`) vs hostname-verified (`verify-full`) contrast on IP SAN miss
- `PostgresTlsCertificateLifecycleIntegrationTests` — expired leaf via `openssl ca`
- Evidence document

## Limitations

- Local PostgreSQL 18.6 Testcontainers fixture only; no live RDS/ACM claim.
- Tracker ledger deferred (exclusive writer).
- Independent human review still required.
