# ENG-201-08 — Focused and full Station regression

**Task:** ENG-201-08 / [#577](https://github.com/Suthankan1/voltgrid/issues/577)
**Observation UTC:** 2026-12-06T06:00:00Z
**Audited main base:** `92ae26d3e81b3fb4468ea0365a5b9d1817d961e6`
**Candidate:** Group D tip (registration IT + this evidence); label **candidate**, not merged main
**Classification:** VERIFY → ALREADY_VERIFIED (local full suite green after OpenSSL toolchain fix)

## Acceptance

Run focused and full Station Maven tests on current tree; attach exact commands, counts, SHA; resolve B-OPENSSL-TLS safely or leave blocked.

## B-OPENSSL-TLS resolution (environment-only)

Host `/usr/bin/openssl` remains OpenSSL **3.0.13** (unchanged system package / crypto policy).

Isolated PATH overlay: `$HOME/bin/openssl` → `docker run --user $(id -u):$(id -g) alpine/openssl` (**OpenSSL 3.5.10**), supporting `x509 -not_before` / `-not_after` used by `KafkaTlsCertificateLifecycleIntegrationTests`. No test assertions weakened; no mocks; no production code change.

Verified: `KafkaTlsCertificateLifecycleIntegrationTests` **2/0/0**.

## Commands

```sh
export PATH="$HOME/bin:$PATH"   # openssl wrapper
cd services/station-service
./mvnw -Dtest=KafkaTlsCertificateLifecycleIntegrationTests test
./mvnw -Dtest=StationRegistrationTransactionIntegrationTests,StationRegistrationServiceTests test
./mvnw -B --no-transfer-progress test
```

## Results (this candidate)

| Suite | Passed | Failed | Errors | Skipped |
| --- | --- | ---: | ---: | ---: |
| `KafkaTlsCertificateLifecycleIntegrationTests` | 2 | 0 | 0 | 0 |
| `StationRegistrationTransactionIntegrationTests` | 2 | 0 | 0 | 0 |
| `StationRegistrationServiceTests` | 4 | 0 | 0 | 0 |
| **Full** `./mvnw -B --no-transfer-progress test` | **817** | **0** | **0** | **0** |

`BUILD SUCCESS`. Log: `/opt/cursor/artifacts/group-d-station-full.log`.

## Limitations

- Full suite evidence is on the Group D **candidate** tip (includes ENG-201-07 IT), not yet merged main. Post-merge re-confirm if required for ledger MERGED claims.
- Shared tracker deferred to #1181.
- Hosted CI must supply its own compatible OpenSSL (or wrapper); do not treat a failed hosted TLS fixture as local success.
- External gates B-SESSION / B-GOV / B-FORK unchanged.
