# ENG-203-09 — Verify secret/certificate rotation

| Field | Value |
| --- | --- |
| Task | `ENG-203-09` / #601 |
| Parent | #5 (VG-203) |
| Audited baseline | `44789c2960256e9681871db88758ca8b5e1b00f9` (`origin/main` after #1212) |
| Tested SHA | `98c735fc23761a34eae97e5050b2a891854fd917` (signed; software tip) |
| Delivery tip | `d494f8b376afb0edc03cd2678842d920af25c277` (signed; includes tracker) |
| Hosted CI | [Release candidate run 50049613568](https://github.com/Suthankan1/voltgrid/actions/runs/50049613568) — SUCCESS on tip `d494f8b3` |
| Codex | No findings on `beb62178515af7a1bcaf2ae928d376b0876af02b` (tip delta after that SHA is docs-only) |
| PR | [#1213](https://github.com/Suthankan1/voltgrid/pull/1213) |
| Credit | ENG-202-02/04/10/11; ENG-203-02…06 dual-trust and credential lifecycle; ADR 0011 / 0018 |
| Classification | VERIFY → IMPLEMENT (HTTP dual-trust cell) + ALREADY_VERIFIED (other planes re-run) |

## Objective

Prove supported identity and transport secrets can rotate without insecure fallback; document rollback / re-enrollment; distinguish local, hosted, config-only, and external-blocked cells.

## Gap

HTTP/TLS dual-trust (overlapping CA bundle) was missing relative to gRPC/Kafka/PostgreSQL lifecycle suites. Other planes already had rotation evidence; this delivery re-ran them on current main and added the HTTP dual-trust cell.

## Changes in this delivery

- `HttpTlsTrustChainIntegrationTests.acceptsRotatedLeafWhenTrustBundleContainsOldAndNewCas` — dual-trust PEM accepts current leaf; retired-only rejects
- Multi-certificate trust PEM loader for the HTTP client fixture
- This evidence document (rotation + rollback matrix)

## Transport / identity rotation matrix

| Credential | Mechanism | Local verified | Hosted | Config-only | External / blocked | Evidence |
| --- | --- | --- | --- | --- | --- | --- |
| HTTP/HTTPS leaf + trust | Overlapping CA trust; hostname verify; expire via `openssl ca` | **Yes** (trust matrix + **new dual-trust**) | Pending this tip | ALB ACM ARN | Live ACM issue/apply | This tip; ENG-203-02 |
| OCPP WSS Basic credential | Hard-cut rotate + live WS fence; re-enroll with new secret | **Yes** | Prior #1205 | — | Live ALB WSS/ACM | ENG-203-03; rotate IT 1/0/0 |
| gRPC TLS | Dual-trust PEM; expired leaf; plaintext refused | **Yes** | Prior #1206 | — | Live ECS cert cutover | ENG-203-04; lifecycle 3/0/0 |
| gRPC `X-Service-Key` | Coordinated redeploy (no dual-key window) | Partial (invalid/missing fail-closed) | Partial | Env inject | Secret distribution | Documented: no previous-key acceptance |
| Kafka TLS | Dual-trust PKCS12; mTLS/ACL matrix | **Yes** | Prior #1207 | ECS SSL plan | MSK/ACM; SASL password rotate | ENG-203-05 |
| PostgreSQL TLS | Dual-trust PEM; `verify-full` | **Yes** | Prior #1208 | Terraform sslmode | Live RDS/ACM | ENG-203-06 |
| PostgreSQL DB password | Secrets Manager ARN → ECS | Reject-only on wire | Config | **Yes** | Managed SM rotation | ENG-203-06; database-secrets.tf |
| Fingerprint HMAC keys | Active + legacy versions; migrate; retire | **Yes** | Prior #1197 | Env keys | Prod KMS | ENG-202-11 |
| Browser-session AES keys | `KEYS` + `ACTIVE_KEY`; seal active; open by `key_id` | **Yes** (runtime original→renewed; retired key fail-closed) | RC browser-sessions | Env keyring | B-SESSION prod | ADR 0018; runtime 6/0/0 |
| OIDC JWKS | Replacement `kid`; outage cache | **Yes** | Prior ENG-202-02 | — | Prod IdP ceremony | ENG-202-02; 7/0/0 |
| OIDC client secret | Redeploy | Minimal fail-closed | Minimal | Env | Prod distribute | Config/redeploy only |
| Terraform ACM/MSK refs | Static ARN / plan wiring | Static scripts | Static | **Yes** | Apply / paid CA | verify-vg203-* |

## Rollback / re-enrollment notes

| Plane | Rollback | Re-enrollment |
| --- | --- | --- |
| TLS dual-trust (HTTP/gRPC/Kafka/PG) | Keep retired+current trust until all peers present new leaf; then drop retired | Issue new leaf under current CA; distribute dual trust first |
| OCPP Basic | Hard cut — old secret denied immediately; do not reactivate `ROTATED`/`REVOKED` | `rotateCredential` then reconnect with new secret |
| Fingerprint HMAC | Keep legacy versions through rewrite window; retiring removes acceptance | Authorize migrates fingerprint to active version |
| Session encryption | Keep prior key IDs through max session TTL; dropping active-only keyring fails closed | New writes use `ACTIVE_KEY`; readers open by stored `key_id` |
| Service key / client secret | Simultaneous redeploy required | Replace env secret; no dual-window |

## Acceptance mapping

| Criterion | Result |
| --- | --- |
| Valid credential succeeds | Covered per plane (HTTP 200; gRPC ACCEPTED; OCPP heartbeat; Kafka/PG SSL; session active) |
| Replacement usable | Dual-trust / rotate / active-key / JWKS replacement cells |
| Old per policy | Hard-cut OCPP; dual-trust overlap; session prior key retained until removed |
| Revoked / expired / untrusted / wrong identity fail | Covered in ENG-203-02…06 + this tip HTTP dual-trust retired-only |
| Missing production secrets fail closed | Prod security config + session missing `ACTIVE_KEY` → 503 |
| Never plaintext / never disable hostname verify | Prod guards + TLS fixtures |
| Rollback does not reactivate revoked | OCPP revoke/rotate status model; session revoke fencing |
| No secret logging | Existing redaction / prior ENG-202 evidence; no new logging added |

## Commands (this tip)

```sh
cd services/operations-service
./mvnw -B --no-transfer-progress -Dtest=HttpTlsTrustChainIntegrationTests,KeycloakAccessTokenPolicyTests,ProductionSecurityConfigurationTests test
# → HttpTlsTrustChainIntegrationTests 2/0/0
# → ProductionSecurityConfigurationTests 7/0/0
# → KeycloakAccessTokenPolicyTests 7/0/0
# → combined 16/0/0

cd services/authorization-service
./mvnw -B --no-transfer-progress -Dtest=PostgresTlsCertificateLifecycleIntegrationTests,GrpcTlsCertificateLifecycleIntegrationTests,AuthorizationGrpcTlsIntegrationTests,TokenFingerprintServiceTests,TokenFingerprintMigrationTests,ProductionSecurityConfigurationTests test
# → combined 29/0/0

cd services/station-service
./mvnw -B --no-transfer-progress -Dtest=KafkaTlsCertificateLifecycleIntegrationTests,KafkaTlsAuthenticationMatrixIntegrationTests,OcppWebSocketSimulatorCredentialRotateIntegrationTests,OcppWebSocketSimulatorCredentialRevokeIntegrationTests,StationCredentialServiceTests,ProductionSecurityConfigurationTests test
# → combined 29/0/0

python3 integration-tests/browser-sessions/test-postgres-store.py -v
# → 5/0/0
node --test integration-tests/browser-sessions/test-postgres-runtime.mjs
# → 6/0/0

python3 tests/infrastructure/verify-vg203-acm-msk-cutover-posture.py
python3 tests/infrastructure/verify-vg203-kafka-wss-effective-settings.py
```

Artifacts: `/opt/cursor/artifacts/eng-203-09-*.log`

## Limitations

- Live ACM/MSK/RDS/IdP certificate and secret ceremonies remain owner/provider gates.
- gRPC service-key and OIDC client-secret rotation are coordinated redeploy (no dual-secret window) by design.
- Kafka SASL_SSL password rotation remains follow-on / external.
- Independent human review still required; agent does not merge.
