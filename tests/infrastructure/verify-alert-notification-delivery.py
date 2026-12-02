"""Mac drill: Prometheus firing alert is delivered to local Alertmanager.

Extends the ServiceDown pending→firing path with a sibling Alertmanager using
the checked-in `local-null` receiver posture (no email/Slack/PagerDuty/webhook).
Proves notification *delivery into Alertmanager*, not production paging.

Also static-checks local compose: Prometheus targets alertmanager:9093 and
alertmanager.yml keeps the null receiver without egress keys.
"""
from __future__ import annotations

import json
import socket
import subprocess
import tempfile
import time
import urllib.error
import urllib.request
from pathlib import Path

PROMETHEUS_IMAGE = "prom/prometheus:v3.13.3"
ALERTMANAGER_IMAGE = "prom/alertmanager:v0.28.1"
PROJECT = "voltgrid-am-delivery"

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


def free_port() -> int:
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        return int(sock.getsockname()[1])


def wait_for(predicate, timeout_seconds: float, description: str, poll_seconds: float = 1.0):
    deadline = time.monotonic() + timeout_seconds
    last_error = None
    while time.monotonic() < deadline:
        try:
            if predicate():
                return
        except Exception as error:  # noqa: BLE001
            last_error = error
        time.sleep(poll_seconds)
    raise SystemExit(f"Timed out waiting for {description}: {last_error}")


def http_json(url: str) -> object:
    with urllib.request.urlopen(url, timeout=5) as response:
        return json.load(response)


def prometheus_get(base_url: str, path: str) -> dict:
    payload = http_json(f"{base_url}{path}")
    if not isinstance(payload, dict) or payload.get("status") != "success":
        raise RuntimeError(f"Prometheus API failure for {path}: {payload}")
    return payload["data"]


def alert_state(base_url: str, name: str) -> str | None:
    alerts = prometheus_get(base_url, "/api/v1/alerts").get("alerts", [])
    for alert in alerts:
        if alert.get("labels", {}).get("alertname") == name:
            return alert.get("state")
    return None


def alertmanager_has_firing(base_url: str, name: str) -> bool:
    alerts = http_json(f"{base_url}/api/v2/alerts")
    if not isinstance(alerts, list):
        raise RuntimeError(f"Unexpected Alertmanager payload: {alerts!r}")
    for alert in alerts:
        labels = alert.get("labels") or {}
        if labels.get("alertname") != name:
            continue
        # v2 uses status.state: active|suppressed|unprocessed
        status = alert.get("status") or {}
        state = status.get("state")
        if state in ("active", "unprocessed") or alert.get("endsAt") in (None, "0001-01-01T00:00:00.000Z"):
            return True
        if state == "active":
            return True
    return False


def write_configs(directory: Path, am_host: str, am_port: int) -> None:
    (directory / "alerts.yml").write_text(
        """
groups:
  - name: voltgrid_am_delivery_drill
    rules:
      - alert: ServiceDown
        expr: vector(1) == 1
        for: 5s
        labels:
          severity: critical
          drill: am-delivery
        annotations:
          summary: "Controlled Alertmanager delivery drill"
""".lstrip(),
        encoding="utf-8",
    )
    (directory / "prometheus.yml").write_text(
        f"""
global:
  scrape_interval: 2s
  evaluation_interval: 2s

rule_files:
  - /etc/prometheus/alerts.yml

alerting:
  alertmanagers:
    - static_configs:
        - targets:
            - {am_host}:{am_port}

scrape_configs: []
""".lstrip(),
        encoding="utf-8",
    )
    (directory / "alertmanager.yml").write_text(
        """
global:
  resolve_timeout: 5m

route:
  receiver: local-null
  group_by: [alertname, severity]
  group_wait: 1s
  group_interval: 5s
  repeat_interval: 1h

receivers:
  - name: local-null
""".lstrip(),
        encoding="utf-8",
    )


def docker(*args: str) -> None:
    subprocess.run(["docker", *args], check=True)


def static_compose_checks(root: Path) -> None:
    prometheus = (root / "observability/local/prometheus.yml").read_text(encoding="utf-8")
    if "alertmanager:9093" not in prometheus:
        raise SystemExit("prometheus.yml must target alertmanager:9093 for local delivery")

    am = (root / "observability/local/alertmanager.yml").read_text(encoding="utf-8")
    if "receiver: local-null" not in am or "- name: local-null" not in am:
        raise SystemExit("alertmanager.yml must keep local-null receiver")
    for key in FORBIDDEN_RECEIVER_KEYS:
        if key in am:
            raise SystemExit(f"alertmanager.yml forbids egress key `{key}`")

    compose = (root / "observability/local/compose.yaml").read_text(encoding="utf-8")
    if "127.0.0.1:9093:9093" not in compose:
        raise SystemExit("compose.yaml must publish Alertmanager on 127.0.0.1:9093")
    if "./alertmanager.yml:/etc/alertmanager/alertmanager.yml:ro" not in compose:
        raise SystemExit("compose.yaml must mount alertmanager.yml read-only")


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    static_compose_checks(root)
    print("Static local Alertmanager delivery wiring OK (null receiver, no egress).")

    prom_port = free_port()
    am_port = free_port()
    prom_name = f"{PROJECT}-prometheus-{prom_port}"
    am_name = f"{PROJECT}-alertmanager-{am_port}"

    with tempfile.TemporaryDirectory(prefix="voltgrid-am-delivery-") as temp:
        config_dir = Path(temp)
        # Prometheus (in Docker) reaches sibling Alertmanager via host-gateway published port.
        write_configs(config_dir, "host.docker.internal", am_port)

        docker(
            "run",
            "-d",
            "--rm",
            "--name",
            am_name,
            "-p",
            f"127.0.0.1:{am_port}:9093",
            "-v",
            f"{config_dir / 'alertmanager.yml'}:/etc/alertmanager/alertmanager.yml:ro",
            ALERTMANAGER_IMAGE,
            "--config.file=/etc/alertmanager/alertmanager.yml",
            "--storage.path=/alertmanager",
            "--web.listen-address=0.0.0.0:9093",
        )
        docker(
            "run",
            "-d",
            "--rm",
            "--name",
            prom_name,
            "--add-host=host.docker.internal:host-gateway",
            "-p",
            f"127.0.0.1:{prom_port}:9090",
            "-v",
            f"{config_dir / 'prometheus.yml'}:/etc/prometheus/prometheus.yml:ro",
            "-v",
            f"{config_dir / 'alerts.yml'}:/etc/prometheus/alerts.yml:ro",
            PROMETHEUS_IMAGE,
            "--config.file=/etc/prometheus/prometheus.yml",
            "--storage.tsdb.path=/prometheus",
            "--web.enable-lifecycle",
        )

        prom_url = f"http://127.0.0.1:{prom_port}"
        am_url = f"http://127.0.0.1:{am_port}"
        try:
            wait_for(
                lambda: prometheus_get(prom_url, "/api/v1/status/config") is not None,
                30,
                "Prometheus readiness",
            )
            wait_for(
                lambda: isinstance(http_json(f"{am_url}/api/v2/status"), dict),
                30,
                "Alertmanager readiness",
            )

            wait_for(
                lambda: alert_state(prom_url, "ServiceDown") == "pending",
                30,
                "ServiceDown pending",
            )
            print("ServiceDown entered pending (delivery drill).")

            wait_for(
                lambda: alert_state(prom_url, "ServiceDown") == "firing",
                45,
                "ServiceDown firing",
            )
            print("ServiceDown entered firing; waiting for Alertmanager intake.")

            wait_for(
                lambda: alertmanager_has_firing(am_url, "ServiceDown"),
                60,
                "Alertmanager received ServiceDown",
            )
            print(
                "Alertmanager received ServiceDown via local-null route "
                "(notification delivery into AM proven; no egress page)."
            )
        finally:
            subprocess.run(["docker", "rm", "-f", prom_name], check=False, capture_output=True)
            subprocess.run(["docker", "rm", "-f", am_name], check=False, capture_output=True)

    print("Still OPEN: production paging rota / PagerDuty / Slack / paid providers.")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except FileNotFoundError as error:
        raise SystemExit(f"docker is required for the Alertmanager delivery drill: {error}") from error
    except urllib.error.URLError as error:
        raise SystemExit(f"HTTP failure during Alertmanager delivery drill: {error}") from error
