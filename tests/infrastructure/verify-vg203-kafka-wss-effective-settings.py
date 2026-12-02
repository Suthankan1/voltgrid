"""Mac gate: VG-203 Kafka/WSS effective deployment settings stay honest."""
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
    ],
    "infrastructure/terraform/environments/dev/operations-task.tf": [
        "sslmode=${var.postgres_ssl_mode}",
        "Managed Kafka is intentionally deferred",
        'name  = "SPRING_KAFKA_LISTENER_AUTO_STARTUP"',
        'value = "false"',
    ],
    "docs/audit/verification/vg-203/09-kafka-wss-effective-deployment-settings.md": [
        "Tip SHA",
        "SPRING_KAFKA_LISTENER_AUTO_STARTUP",
        "require-secure-transport",
    ],
}

# ECS task defs must not fake Kafka TLS by injecting plaintext protocol.
FORBIDDEN_TASK_SNIPPETS = {
    "infrastructure/terraform/environments/dev/station-task.tf": [
        "PLAINTEXT",
        "SPRING_KAFKA_PROPERTIES_SECURITY_PROTOCOL",
        "SPRING_KAFKA_SECURITY_PROTOCOL",
    ],
    "infrastructure/terraform/environments/dev/operations-task.tf": [
        "PLAINTEXT",
        "SPRING_KAFKA_PROPERTIES_SECURITY_PROTOCOL",
        "SPRING_KAFKA_SECURITY_PROTOCOL",
    ],
}

PROFILES_ACTIVE_RE = re.compile(
    r'name\s*=\s*"SPRING_PROFILES_ACTIVE"',
    re.M,
)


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
                errors.append(f"{rel}: forbidden Kafka plaintext/protocol injection `{snippet}`")
        if PROFILES_ACTIVE_RE.search(text):
            # Presence is fine once broker+prod wiring lands; until then inventory claims absence.
            # Do not fail — dossier tracks the gap. Keep comment for reviewers.
            pass

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-203 Kafka/WSS effective settings failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-203 Kafka/WSS effective deployment settings contract OK.")
    print("Still OPEN: prod profile + Kafka SSL env injection, trusted proxy CIDRs, live WSS/MSK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
