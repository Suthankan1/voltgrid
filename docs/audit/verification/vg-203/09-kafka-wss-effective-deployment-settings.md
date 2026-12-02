# VG-203 — Kafka / WSS effective deployment settings inventory

Dated 2026-12-02 (Asia/Colombo). Refs [#5](https://github.com/Suthankan1/voltgrid/issues/5) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #5).

Complements ACM/MSK posture in [08-…](08-acm-msk-cutover-posture.md) and local TLS wire cells in `04-…`–`07-…`. Documents what checked-in Spring defaults + Terraform ECS task env would make **effective** for Kafka security protocol and OCPP WSS/secure-transport — without AWS apply, live broker reachability, or cloud WSS acceptance.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `775e59919d37365f672de13f62b33e728e15e3d9` (`#325` on `main`) |

## Effective settings matrix (in-repo)

| Surface | Source of truth | Effective value today | Prod-ready? |
| --- | --- | --- | --- |
| OCPP require WSS / HTTPS | `voltgrid.ocpp.require-secure-transport` default `true` in `ProductionSecurityConfiguration` + `OcppHandshakeInterceptor` | Secure transport required when property true; prod profile refuses startup if false | Guard present; ECS task does **not** set `SPRING_PROFILES_ACTIVE=prod` |
| OCPP trusted proxy CIDRs | `voltgrid.ocpp.trusted-proxy-cidrs` default empty | Empty → proxy-forwarded proto not trusted | Intentional fail-closed; cloud peer ranges still OPEN |
| ALB edge for WSS/HTTPS | `aws_lb_listener.https` port `443` / `HTTPS` + `var.acm_certificate_arn` | Listener wiring only | Cert issuance / apply still OPEN (`08-…`) |
| JDBC `sslmode` | `var.postgres_ssl_mode` constrained to `verify-full`; injected into `STATION_DB_URL` / `OPERATIONS_DB_URL` / authorization URL | `verify-full` in planned task env | Wiring present; live RDS reachability not claimed |
| Kafka security protocol (Station) | `ProductionSecurityConfiguration` accepts only `SSL` / `SASL_SSL` under `prod`/`production` | Default property chain falls back to `PLAINTEXT` unless overridden | **Gap:** station ECS task injects neither `SPRING_KAFKA_*SECURITY_PROTOCOL` nor bootstrap servers |
| Kafka consumers (Operations) | `operations-task.tf` sets `SPRING_KAFKA_LISTENER_AUTO_STARTUP=false` with comment that managed Kafka is deferred | Listeners stay stopped in AWS dev task def | Intentional deferral — not a false SSL claim |
| MSK / broker topology | No `aws_msk_*` resources (gated in `08-…`) | None | OPEN |

## Automated Mac evidence

```bash
python3 tests/infrastructure/verify-vg203-kafka-wss-effective-settings.py

cd services/station-service
./mvnw -Dtest=ProductionSecurityConfigurationTests,OcppHandshakeTransportSecurityTests test

cd ../operations-service
./mvnw -Dtest=ProductionSecurityConfigurationTests test
```

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| In-repo effective Kafka/WSS settings inventory + static gate (this dossier) | `FIXED` (docs + Mac gate) | Platform |
| Inject `prod` profile + `SSL`/`SASL_SSL` Kafka protocol into ECS once broker exists | Plan-only wiring `FIXED` in [10-…](10-kafka-ssl-prod-profile-plan-wiring.md); flip still `OPEN` until real broker + prod secrets | Infra |
| Trusted proxy CIDR + live WSS termination acceptance | `OPEN` (no guessed CIDRs) | Platform + SRE |
| MSK / managed Kafka provision | `OPEN` (see `08-…`) | Infra |

## Explicit non-claims

- Closure of [#5](https://github.com/Suthankan1/voltgrid/issues/5) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- AWS apply, live Kafka/MSK reachability, or reverse-proxy end-to-end WSS proof
- Edits to open lanes `#308`, `#314`–`#316`, `#319`, `#321`–`#326`
