# VG-203 Verification Evidence

This directory contains verification evidence for **[VG-203][P0] Transport encryption and network boundary hardening** (issue [#5](https://github.com/Suthankan1/voltgrid/issues/5)).

## Artifacts

1. [01-local-observability-boundary.md](./01-local-observability-boundary.md): SEC-006 loopback binding on host ports for local observability stack (Jaeger, Prometheus, OTel Collector).
2. [02-transport-encryption-and-network-boundaries.md](./02-transport-encryption-and-network-boundaries.md): Detailed verification evidence covering:
   - Threat and trust boundaries (WSS, HTTPS, gRPC TLS, Kafka SSL, PostgreSQL verify-full).
   - Terraform edge hardening (ALB HTTP->HTTPS 301 redirect, `/operations*` routing, JDBC sslmode enforcement).
   - Backend transport security guards in Station, Operations, and Authorization services.
   - Complete positive and negative test results (plaintext rejection, wrong CA, missing service key, rogue forwarded headers).
   - Certificate and secret lifecycle / rotation runbook.

- [03-ocpp-proxy-trust.md](03-ocpp-proxy-trust.md) — Native request and explicit proxy peer checks for OCPP transport.
- [04-kafka-tls-wire.md](04-kafka-tls-wire.md) — Local Kafka SSL listener wire matrix (trusted / plaintext / untrusted CA).
- [05-certificate-expiry-and-rotation.md](05-certificate-expiry-and-rotation.md) — PostgreSQL CA-signed expired leaf rejection and dual-trust rotation acceptance.
- [06-kafka-certificate-expiry-and-rotation.md](06-kafka-certificate-expiry-and-rotation.md) — Kafka SSL expired leaf rejection and dual-trust rotation acceptance.
- [07-grpc-certificate-expiry-and-rotation.md](07-grpc-certificate-expiry-and-rotation.md) — gRPC TLS expired leaf rejection, dual-trust rotation, and no plaintext fallback.
- [08-acm-msk-cutover-posture.md](08-acm-msk-cutover-posture.md) — ACM ALB ARN wiring inventory; no MSK resources; human cutover checklist still OPEN.
- [09-kafka-wss-effective-deployment-settings.md](09-kafka-wss-effective-deployment-settings.md) — Effective Kafka protocol + OCPP WSS/secure-transport settings from Spring + Terraform (Mac inventory; no live cloud claim).
- [10-kafka-ssl-prod-profile-plan-wiring.md](10-kafka-ssl-prod-profile-plan-wiring.md) — Plan-only gated ECS `prod` + `SSL`/`SASL_SSL` wiring (broker-absent default; no MSK apply / no guessed CIDRs).

