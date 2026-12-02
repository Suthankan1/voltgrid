"""Mac gate: VG-203 Kafka/WSS effective settings + plan-only SSL/prod wiring."""
from __future__ import annotations

import re
import sys
from pathlib import Path

REQUIRED_SNIPPETS = {
    "services/station-service/src/main/java/com/voltgrid/station/ProductionSecurityConfiguration.java": [
        '@Profile({"prod", "production"})',
        "voltgrid.ocpp.require-secure-transport:true",
        "spring.kafka.properties.security.protocol",
        'return "SSL".equals(upper) || "SASL_SSL".equals(upper);',
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/ProductionSecurityConfiguration.java": [
        '@Profile({"prod", "production"})',
        "spring.kafka.properties.security.protocol",
        'return "SSL".equals(upper) || "SASL_SSL".equals(upper);',
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/ocpp/OcppHandshakeInterceptor.java": [
        "voltgrid.ocpp.require-secure-transport",
        "voltgrid.ocpp.trusted-proxy-cidrs",
        "requireSecureTransport && !isSecureTransport(request)",
    ],
    "infrastructure/terraform/environments/dev/variables.tf": [
        'variable "postgres_ssl_mode"',
        'var.postgres_ssl_mode == "verify-full"',
        'variable "managed_kafka_broker_present"',
        "default     = false",
        'variable "kafka_bootstrap_servers"',
        'variable "kafka_security_protocol"',
        'contains(["SSL", "SASL_SSL"], var.kafka_security_protocol)',
        "PLAINTEXT is forbidden",
        "no guessed brokers",
    ],
    "infrastructure/terraform/environments/dev/locals.tf": [
        "managed_kafka_env = var.managed_kafka_broker_present ? [",
        'name  = "SPRING_PROFILES_ACTIVE"',
        'value = "prod"',
        'name  = "SPRING_KAFKA_BOOTSTRAP_SERVERS"',
        'name  = "SPRING_KAFKA_PROPERTIES_SECURITY_PROTOCOL"',
        "value = var.kafka_security_protocol",
    ],
    "infrastructure/terraform/environments/dev/load-balancer.tf": [
        "resource \"aws_lb_listener\" \"https\"",
        "port              = 443",
        'protocol          = "HTTPS"',
        "certificate_arn   = var.acm_certificate_arn",
    ],
    "infrastructure/terraform/environments/dev/station-task.tf": [
        "sslmode=${var.postgres_ssl_mode}",
        'name  = "OUTBOX_RELAY_ENABLED"',
        "local.managed_kafka_env",
    ],
    "infrastructure/terraform/environments/dev/operations-task.tf": [
        "sslmode=${var.postgres_ssl_mode}",
        "Managed Kafka is intentionally deferred",
        'name  = "SPRING_KAFKA_LISTENER_AUTO_STARTUP"',
        'value = "false"',
        "local.managed_kafka_env",
    ],
    "infrastructure/terraform/environments/dev/terraform.tfvars.example": [
        "managed_kafka_broker_present = false",
        'kafka_bootstrap_servers      = ""',
        'kafka_security_protocol      = "SASL_SSL"',
        "no guessed CIDRs",
    ],
    "docs/audit/verification/vg-203/09-kafka-wss-effective-deployment-settings.md": [
        "Tip SHA",
        "SPRING_KAFKA_LISTENER_AUTO_STARTUP",
        "require-secure-transport",
    ],
    "docs/audit/verification/vg-203/10-kafka-ssl-prod-profile-plan-wiring.md": [
        "Tip SHA",
        "managed_kafka_broker_present",
        "SASL_SSL",
        "no MSK",
    ],
}

FORBIDDEN_TASK_SNIPPETS = {
    "infrastructure/terraform/environments/dev/station-task.tf": [
        "PLAINTEXT",
    ],
    "infrastructure/terraform/environments/dev/operations-task.tf": [
        "PLAINTEXT",
    ],
    "infrastructure/terraform/environments/dev/variables.tf": [
        '"PLAINTEXT"',
    ],
    "infrastructure/terraform/environments/dev/locals.tf": [
        "PLAINTEXT",
    ],
}

# Unconditional (non-gated) prod/protocol injection in task files is forbidden.
UNCONDITIONAL_INJECTION_RE = {
    "infrastructure/terraform/environments/dev/station-task.tf": re.compile(
        r'environment\s*=\s*\[[\s\S]*?name\s*=\s*"SPRING_(?:PROFILES_ACTIVE|KAFKA_PROPERTIES_SECURITY_PROTOCOL)"',
        re.M,
    ),
    "infrastructure/terraform/environments/dev/operations-task.tf": re.compile(
        r'environment\s*=\s*\[[\s\S]*?name\s*=\s*"SPRING_(?:PROFILES_ACTIVE|KAFKA_PROPERTIES_SECURITY_PROTOCOL)"',
        re.M,
    ),
}

MSK_RESOURCE_RE = re.compile(r'\bresource\s+"aws_msk_', re.M)


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    errors: list[str] = []

    for rel, snippets in REQUIRED_SNIPPETS.items():
        path = root / rel
        if not path.is_file():
            errors.append(f"missing file: {rel}")
            continue
        text = path.read_text(encoding="utf-8")
        for snippet in snippets:
            if snippet not in text:
                errors.append(f"{rel}: missing `{snippet}`")

    for rel, snippets in FORBIDDEN_TASK_SNIPPETS.items():
        text = (root / rel).read_text(encoding="utf-8")
        for snippet in snippets:
            if snippet in text:
                errors.append(f"{rel}: forbidden Kafka plaintext token `{snippet}`")

    for rel, pattern in UNCONDITIONAL_INJECTION_RE.items():
        text = (root / rel).read_text(encoding="utf-8")
        if pattern.search(text):
            errors.append(
                f"{rel}: unconditional SPRING_PROFILES_ACTIVE / Kafka protocol "
                "injection — must stay behind local.managed_kafka_env"
            )

    terraform_root = root / "infrastructure" / "terraform"
    for path in terraform_root.rglob("*.tf"):
        text = path.read_text(encoding="utf-8")
        if MSK_RESOURCE_RE.search(text):
            errors.append(f"{path.relative_to(root)}: forbidden aws_msk_* resource (no MSK apply)")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-203 Kafka/WSS effective settings failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-203 Kafka/WSS effective settings + plan-only SSL/prod wiring contract OK.")
    print("Default remains broker-absent; trusted proxy CIDRs and live WSS/MSK still OPEN.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
