# ENG-203-01 — Inventory every transport (TLS/auth settings)

| Field | Value |
| --- | --- |
| Task | `ENG-203-01` / #592 |
| Parent | #5 (VG-203) |
| Tested SHA | `16c0d06842ebc09deaef88a833ecfef5f8f374cc` (signed) |
| Candidate base | `4c9136540f9268c03cbb9555d606791e43dfa737` (`origin/main` after #1201) |
| Credit | ADR 0011; [`docs/audit/verification/vg-203/`](../../verification/vg-203/README.md) especially `02-…`, `09-…`, `10-…`; ProductionSecurityConfiguration guards |

## Acceptance mapping

| Criterion | Disposition |
| --- | --- |
| Record effective TLS/auth settings for HTTP, WSS, gRPC, Kafka, PostgreSQL, ALB and internal service calls | Inventory table below (in-repo effective settings on this tip) |
| Trace parent criteria to source/tests | Paths + focused Maven/static gates re-run this tip |
| Record SHA/commands/counts/limitations | This document |

## Effective transport inventory (current tip)

| Surface | Protocol / port | Effective in-repo setting | Source of truth | Local compose | Production posture |
| --- | --- | --- | --- | --- | --- |
| Edge ALB | HTTPS 443 only | `aws_lb_listener.https` on 443 + ACM cert ARN; SG public ingress 443 only (no HTTP:80 listener/redirect in current Terraform) | `load-balancer.tf`, `security.tf` | N/A | Cert issuance/apply **OPEN** (VG-203 `08`); historical “80→301” claim in older VG-203 prose is **not** current HCL |
| Operator/Driver BFF → backends | HTTPS / HTTP | Browser opaque cookie; BFF→services Bearer over configured base URL | `apps/*/src/lib/auth.ts`; compose uses `http://station-service:8080` | HTTP inside compose network | Edge TLS via ALB; app TLS termination not claimed here |
| OCPP EVSE → Station | WSS (OCPP 2.0.1) | `voltgrid.ocpp.require-secure-transport` default **true** under prod guards; rejects `ws`/`http` and bad `X-Forwarded-Proto` | `ProductionSecurityConfiguration`; `OcppHandshakeInterceptor` | Bind `127.0.0.1:8080`; secure-transport may be relaxed in non-prod fixtures | Guard present; trusted-proxy CIDRs empty (fail-closed); live WSS acceptance **OPEN** |
| Station → Authorization | gRPC (+ optional TLS) | Client `spring.grpc…ssl.enabled` default **true**; server Netty TLS + `X-Service-Key` | `application.properties`; `AuthorizationGrpcTlsIntegrationTests` | Compose sets `AUTHORIZATION_GRPC_TLS_ENABLED=false` for local | TLS required in prod profiles; plaintext rejected |
| Station/Ops → Kafka | Kafka client | Prod profile accepts only `SSL` / `SASL_SSL` | `ProductionSecurityConfiguration` | `KAFKA_BOOTSTRAP_SERVERS=kafka:29092` (plaintext local) | ECS Kafka SSL inject still plan-only until broker exists (`09`/`10`) |
| Services → PostgreSQL | JDBC | Prod requires `sslmode=verify-full` (or equivalent `ssl=true`) | ProductionSecurityConfiguration; Terraform `postgres_ssl_mode` | Local JDBC without verify-full | Task env injects `verify-full`; live RDS proof **OPEN** |
| Internal HTTP (Ops↔Station) | HTTP/HTTPS | Station access base URL env | `VOLTGRID_STATION_ACCESS_BASE_URL` in compose/task defs | HTTP service DNS | Edge HTTPS; east-west mTLS not claimed |
| Local observability | OTLP/UI | Loopback-bound ports | VG-203 `01-local-observability-boundary.md` | `127.0.0.1` binds | Not production ingress |

## Commands (this tip)

```sh
cd services/station-service
./mvnw -Dtest=ProductionSecurityConfigurationTests,OcppHandshakeTransportSecurityTests test
# → 10/0/0 and 11/0/0

cd services/authorization-service
./mvnw -Dtest=ProductionSecurityConfigurationTests,AuthorizationGrpcTlsIntegrationTests test
# → 6/0/0 and 5/0/0

cd services/operations-service
./mvnw -Dtest=ProductionSecurityConfigurationTests test
# → 7/0/0

python3 tests/infrastructure/verify-vg203-kafka-wss-effective-settings.py
# → OK (static contract)
```

Artifacts: `/opt/cursor/artifacts/eng-203-01-station-transport.log`, `eng-203-01-authz-transport.log`, `eng-203-01-ops-transport.log`, `eng-203-01-vg203-static.log`

## Changes in this delivery

- Evidence inventory only (no production code)

## Limitations

- No AWS apply, live MSK/RDS/WSS termination, or ACM cutover claimed.
- Local compose intentionally uses plaintext Kafka and optional gRPC TLS off — must not be copied to production profiles.
- Trusted proxy CIDR population and ECS `prod`+Kafka SSL flip remain ENG-203 follow-ons / owner-infra gates.
- Tracker ledger not edited here (exclusive writer on Batch 007 merge follow-up).
- Independent human review still required.
