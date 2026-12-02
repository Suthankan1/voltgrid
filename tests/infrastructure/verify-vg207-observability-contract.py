"""Mac gate: VG-207 ServiceDown + trace/redaction + local AM tip contracts stay wired."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "observability/local/alerts.yml": [
        "alert: ServiceDown",
    ],
    "observability/local/prometheus.yml": [
        "/etc/prometheus/alerts.yml",
        "alertmanager:9093",
    ],
    "observability/local/compose.yaml": [
        "./alerts.yml:/etc/prometheus/alerts.yml:ro",
        "alertmanager",
        "./alertmanager.yml:/etc/alertmanager/alertmanager.yml:ro",
    ],
    "observability/local/alertmanager.yml": [
        "receiver: local-null",
        "- name: local-null",
    ],
    "tests/infrastructure/verify-service-down-alert-recovery.py": [
        'alert: ServiceDown',
        'ServiceDown entered pending while the drill target was down.',
        'ServiceDown entered firing after the for-duration.',
        'ServiceDown cleared after the drill target recovered; up=1.',
    ],
    "tests/infrastructure/verify-alert-notification-delivery.py": [
        "FORBIDDEN_RECEIVER_KEYS",
        "local-null",
        "alertmanager:9093",
    ],
    "tests/infrastructure/verify-metric-cardinality-labels.py": [
        "ALLOWED_TAG_KEYS",
        "FORBIDDEN_TAG_KEYS",
        'meterRegistry\\.(?:counter|timer|gauge)',
    ],
    "tests/infrastructure/verify-local-observability-ports.py": [
        "127.0.0.1",
    ],
    "tests/infrastructure/verify-alert-paging-ownership-inventory.py": [
        "DISABLED",
    ],
    "tests/infrastructure/verify-sli-candidate-inventory.py": [
        "voltgrid",
    ],
    "docs/audit/verification/vg-207/03-service-down-alert-recovery.md": [
        "verify-service-down-alert-recovery.py",
        "ServiceDown",
    ],
    "docs/audit/verification/vg-207/04-trace-propagation-and-redaction-smoke.md": [
        "StationStatusOutboxWriterTracePropagationTests",
        "traceparent",
    ],
    "docs/audit/verification/vg-207/06-local-alertmanager-null-receiver.md": [
        "local-null",
    ],
    "docs/audit/verification/vg-207/08-metric-cardinality-bounded-load.md": [
        "verify-metric-cardinality-labels.py",
    ],
    "docs/audit/verification/vg-207/09-alert-notification-local-delivery.md": [
        "verify-alert-notification-delivery.py",
    ],
    "docs/audit/verification/vg-207/10-observability-tip-regression.md": [
        "Tip SHA",
        "verify-service-down-alert-recovery.py",
        "verify-alert-notification-delivery.py",
        "verify-metric-cardinality-labels.py",
    ],
    "docs/audit/verification/vg-207/README.md": [
        "10-observability-tip-regression.md",
        "03-service-down-alert-recovery.md",
        "09-alert-notification-local-delivery.md",
    ],
}

FORBIDDEN = {
    "observability/local/alertmanager.yml": [
        "pagerduty_configs",
        "slack_configs",
        "webhook_configs",
        "email_configs",
    ],
}


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    errors: list[str] = []

    for rel, snippets in REQUIRED.items():
        path = root / rel
        if not path.is_file():
            errors.append(f"missing file: {rel}")
            continue
        text = path.read_text(encoding="utf-8")
        for snippet in snippets:
            if snippet.startswith("meterRegistry"):
                import re

                if not re.search(snippet, text):
                    errors.append(f"{rel}: missing regex `{snippet}`")
                continue
            if snippet not in text:
                errors.append(f"{rel}: missing `{snippet}`")

    for rel, snippets in FORBIDDEN.items():
        text = (root / rel).read_text(encoding="utf-8")
        for snippet in snippets:
            if snippet in text:
                errors.append(f"{rel}: forbidden egress paging key `{snippet}`")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-207 observability tip contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-207 ServiceDown + trace/redaction + local AM tip contract OK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
