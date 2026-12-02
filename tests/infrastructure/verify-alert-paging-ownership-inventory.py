"""Mac gate: alert catalogue + honest Alertmanager/paging gap inventory.

Confirms checked-in Prometheus rules and OPS-03 paid-messaging DISABLED state.
Does not start Docker services or claim production paging delivery.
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

    compose = compose_path.read_text(encoding="utf-8")
    if "./alerts.yml:/etc/prometheus/alerts.yml:ro" not in compose:
        errors.append("compose.yaml: Prometheus must mount ./alerts.yml read-only")
    if re.search(r"(?i)alertmanager", compose):
        errors.append(
            "compose.yaml: Alertmanager unexpectedly present — update vg-207/05 disposition before removing this guard"
        )
    if "127.0.0.1:9091:9090" not in compose:
        errors.append("compose.yaml: Prometheus must publish on 127.0.0.1:9091")

    dispatch = dispatch_path.read_text(encoding="utf-8")
    if "PAID_PROVIDER_MODE = PaidMessagingProviderMode.DISABLED" not in dispatch:
        errors.append("NotificationDispatchService: PAID_PROVIDER_MODE must remain DISABLED")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"Alert/paging ownership inventory failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("Alert catalogue + compose mounts OK; Alertmanager absent (documented gap).")
    print("OPS-03 paid messaging remains DISABLED (local capture only).")
    print("Still not claimed: production paging rota, Alertmanager receivers, measured SLOs.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
