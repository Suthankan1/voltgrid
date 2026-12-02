"""Mac gate: alert catalogue + local Alertmanager null-receiver inventory.

Confirms checked-in Prometheus rules, Prometheus→Alertmanager wiring, null
receiver (no egress), and OPS-03 paid-messaging DISABLED.
Does not start long-lived stacks or claim production paging delivery.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

EXPECTED_ALERTS = {
    "ServiceDown": "critical",
    "StationRelayLagHigh": "warning",
    "StationQuarantinedEventsDetected": "critical",
    "OcppHandshakeFailureRateHigh": "warning",
    "OperationsProjectionLagHigh": "warning",
}

FORBIDDEN_RECEIVER_KEYS = (
    "email_configs",
    "slack_configs",
    "pagerduty_configs",
    "opsgenie_configs",
    "webhook_configs",
    "victorops_configs",
    "pushover_configs",
    "sns_configs",
    "telegram_configs",
    "msteams_configs",
)


def parse_alert_severities(alerts_text: str) -> dict[str, str]:
    found: dict[str, str] = {}
    current: str | None = None
    for line in alerts_text.splitlines():
        alert_match = re.match(r"\s+- alert:\s+(\S+)\s*$", line)
        if alert_match:
            current = alert_match.group(1)
            continue
        sev_match = re.match(r"\s+severity:\s+(\S+)\s*$", line)
        if sev_match and current is not None:
            found[current] = sev_match.group(1)
            current = None
    return found


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    alerts_path = root / "observability" / "local" / "alerts.yml"
    prometheus_path = root / "observability" / "local" / "prometheus.yml"
    compose_path = root / "observability" / "local" / "compose.yaml"
    alertmanager_path = root / "observability" / "local" / "alertmanager.yml"
    dispatch_path = (
        root
        / "services"
        / "operations-service"
        / "src"
        / "main"
        / "java"
        / "com"
        / "voltgrid"
        / "operations"
        / "application"
        / "notification"
        / "NotificationDispatchService.java"
    )

    errors: list[str] = []

    alerts = parse_alert_severities(alerts_path.read_text(encoding="utf-8"))
    for name, severity in EXPECTED_ALERTS.items():
        if alerts.get(name) != severity:
            errors.append(f"alerts.yml: expected {name} severity={severity}, got {alerts.get(name)!r}")

    prometheus = prometheus_path.read_text(encoding="utf-8")
    if "/etc/prometheus/alerts.yml" not in prometheus:
        errors.append("prometheus.yml: missing rule_files entry for /etc/prometheus/alerts.yml")
    if "alertmanager:9093" not in prometheus:
        errors.append("prometheus.yml: must target alertmanager:9093 under alerting.alertmanagers")

    compose = compose_path.read_text(encoding="utf-8")
    if "./alerts.yml:/etc/prometheus/alerts.yml:ro" not in compose:
        errors.append("compose.yaml: Prometheus must mount ./alerts.yml read-only")
    if "alertmanager:" not in compose:
        errors.append("compose.yaml: Alertmanager service missing")
    if "./alertmanager.yml:/etc/alertmanager/alertmanager.yml:ro" not in compose:
        errors.append("compose.yaml: Alertmanager must mount ./alertmanager.yml read-only")
    if "127.0.0.1:9091:9090" not in compose:
        errors.append("compose.yaml: Prometheus must publish on 127.0.0.1:9091")
    if "127.0.0.1:9093:9093" not in compose:
        errors.append("compose.yaml: Alertmanager must publish on 127.0.0.1:9093")

    am = alertmanager_path.read_text(encoding="utf-8")
    if "receiver: local-null" not in am:
        errors.append("alertmanager.yml: default route must use receiver local-null")
    if "- name: local-null" not in am:
        errors.append("alertmanager.yml: receivers must define local-null")
    for key in FORBIDDEN_RECEIVER_KEYS:
        if key in am:
            errors.append(f"alertmanager.yml: forbidden egress receiver key `{key}`")

    dispatch = dispatch_path.read_text(encoding="utf-8")
    if "PAID_PROVIDER_MODE = PaidMessagingProviderMode.DISABLED" not in dispatch:
        errors.append("NotificationDispatchService: PAID_PROVIDER_MODE must remain DISABLED")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"Alert/paging ownership inventory failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("Alert catalogue OK; Prometheus→Alertmanager wired; local-null receiver (no egress).")
    print("OPS-03 paid messaging remains DISABLED (local capture only).")
    print("Still not claimed: production paging rota, paid providers, measured SLOs.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
