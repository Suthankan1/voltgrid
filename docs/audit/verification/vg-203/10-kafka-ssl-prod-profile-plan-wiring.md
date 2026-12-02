# VG-203 — Kafka SSL + prod profile plan-only ECS wiring

Dated 2026-12-02 (Asia/Colombo). Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen [#5](https://github.com/Suthankan1/voltgrid/issues/5)).

Closes the **software / Terraform plan-only** half of the `09-…` disposition row “Inject `prod` profile + `SSL`/`SASL_SSL` Kafka protocol into ECS once broker exists”. Complements [09-…](09-kafka-wss-effective-deployment-settings.md) and [08-…](08-acm-msk-cutover-posture.md).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `aaac6c0554cd49e1c01bc209ee914293a94e536a` (`#428` lineage; current origin/main) |

## Change

| Item | Delivery |
| --- | --- |
| `managed_kafka_broker_present` | Bool, **default `false`** — broker absent / no MSK |
| `kafka_bootstrap_servers` | Empty by default; required non-empty only when flag true; empty when flag false (no guessed hosts) |
| `kafka_security_protocol` | Validated `SSL` \| `SASL_SSL` only (`PLAINTEXT` forbidden) |
| `local.managed_kafka_env` | When flag true: inject `SPRING_PROFILES_ACTIVE=prod`, bootstrap, `SPRING_KAFKA_PROPERTIES_SECURITY_PROTOCOL` |
| Station + Operations task defs | `concat(..., local.managed_kafka_env)` — gated; default injects nothing |
| Operations listeners | Remain `SPRING_KAFKA_LISTENER_AUTO_STARTUP=false` even after flag flip (consumer cutover separate) |

## Automated evidence

```bash
python3 tests/infrastructure/verify-vg203-kafka-wss-effective-settings.py

cd infrastructure/terraform/environments/dev
terraform fmt -check -recursive
terraform init -backend=false
terraform validate
```

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| Plan-only gated prod + SSL/SASL_SSL ECS wiring (this dossier) | `FIXED` (Terraform + Mac gate) | Platform |
| Flip `managed_kafka_broker_present` with real bootstrap + prod JWT/JWKS/service keys | `OPEN` | Infra |
| Trusted proxy CIDRs (no guessed ranges) | `OPEN` | Platform + SRE |
| MSK / managed Kafka provision | `OPEN` (see `08-…`) — **not** claimed; no `aws_msk_*` | Infra |
| Live WSS / broker reachability | `OPEN` | Platform + SRE |

## Explicit non-claims

- AWS apply, MSK create, ACM issuance, or live broker reachability
- Guessed IdP / proxy / broker CIDRs or hostnames
- Closure of #5 / #64
- Freeze attestation
