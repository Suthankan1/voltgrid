"""Exercise ServiceDown pending → firing → recovery against a local Prometheus."""
from __future__ import annotations

import json
import socket
import subprocess
import tempfile
import threading
import time
import urllib.error
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

PROMETHEUS_IMAGE = "prom/prometheus:v3.13.3"
PROJECT = "voltgrid-alert-drill"


class MetricsHandler(BaseHTTPRequestHandler):
    def do_GET(self):  # noqa: N802
        body = b"# TYPE up gauge\nup 1\n"
        self.send_response(200)
        self.send_header("Content-Type", "text/plain; version=0.0.4")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, format, *args):  # noqa: A003
        return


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


def prometheus_get(base_url: str, path: str) -> dict:
    with urllib.request.urlopen(f"{base_url}{path}", timeout=5) as response:
        payload = json.load(response)
    if payload.get("status") != "success":
        raise RuntimeError(f"Prometheus API failure for {path}: {payload}")
    return payload["data"]


def alert_state(base_url: str, name: str) -> str | None:
    alerts = prometheus_get(base_url, "/api/v1/alerts").get("alerts", [])
    for alert in alerts:
        if alert.get("labels", {}).get("alertname") == name:
            return alert.get("state")
    return None


def write_drill_config(directory: Path, target_host: str, target_port: int) -> None:
    (directory / "alerts.yml").write_text(
        """
groups:
  - name: voltgrid_alert_drill
    rules:
      - alert: ServiceDown
        expr: up{job="drill-target"} == 0
        for: 10s
        labels:
          severity: critical
        annotations:
          summary: "Drill target is unreachable"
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

scrape_configs:
  - job_name: drill-target
    static_configs:
      - targets:
          - {target_host}:{target_port}
        labels:
          service: drill-target
          environment: local
""".lstrip(),
        encoding="utf-8",
    )


def docker(*args: str) -> None:
    subprocess.run(["docker", *args], check=True)


def main() -> None:
    root = Path(__file__).resolve().parents[2]
    prom_port = free_port()
    target_port = free_port()
    container = f"{PROJECT}-prometheus-{prom_port}"

    with tempfile.TemporaryDirectory(prefix="voltgrid-alert-drill-") as temp:
        config_dir = Path(temp)
        # From inside the container, Docker Desktop publishes host loopback services on host.docker.internal.
        write_drill_config(config_dir, "host.docker.internal", target_port)

        docker(
            "run",
            "-d",
            "--rm",
            "--name",
            container,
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

        base_url = f"http://127.0.0.1:{prom_port}"
        try:
            wait_for(
                lambda: prometheus_get(base_url, "/api/v1/status/config") is not None,
                30,
                "Prometheus readiness",
            )

            wait_for(
                lambda: alert_state(base_url, "ServiceDown") == "pending",
                30,
                "ServiceDown pending",
            )
            print("ServiceDown entered pending while the drill target was down.")

            wait_for(
                lambda: alert_state(base_url, "ServiceDown") == "firing",
                45,
                "ServiceDown firing",
            )
            print("ServiceDown entered firing after the for-duration.")

            server = ThreadingHTTPServer(("127.0.0.1", target_port), MetricsHandler)
            thread = threading.Thread(target=server.serve_forever, daemon=True)
            thread.start()
            try:
                wait_for(
                    lambda: alert_state(base_url, "ServiceDown") is None,
                    45,
                    "ServiceDown recovery",
                )
                up_value = prometheus_get(
                    base_url,
                    '/api/v1/query?query=up{job="drill-target"}',
                )["result"][0]["value"][1]
                if up_value != "1":
                    raise SystemExit(f"Expected up=1 after recovery, got {up_value}")
                print("ServiceDown cleared after the drill target recovered; up=1.")
            finally:
                server.shutdown()
                server.server_close()
                thread.join(timeout=5)
        finally:
            subprocess.run(["docker", "rm", "-f", container], check=False, capture_output=True)

    # Keep the repository compose contract honest: alerts.yml must be mounted.
    compose = subprocess.check_output(
        ["docker", "compose", "-f", "observability/local/compose.yaml", "config", "--format", "json"],
        cwd=root,
        text=True,
    )
    prometheus = json.loads(compose)["services"]["prometheus"]
    mounts = {
        (
            volume.get("source") or volume.get("type"),
            volume.get("target"),
        )
        for volume in prometheus.get("volumes", [])
    }
    expected_alert_mount = (
        str((root / "observability/local/alerts.yml").resolve()),
        "/etc/prometheus/alerts.yml",
    )
    # Compose config may emit absolute or relative sources depending on engine; accept either.
    alert_mounted = any(
        target == "/etc/prometheus/alerts.yml"
        and str(source).endswith("observability/local/alerts.yml")
        for source, target in mounts
    )
    if not alert_mounted:
        raise SystemExit(f"Prometheus compose is missing alerts.yml mount: {sorted(mounts)}")
    print("Local Prometheus compose mounts alerts.yml on loopback.")


if __name__ == "__main__":
    try:
        main()
    except urllib.error.URLError as error:
        raise SystemExit(f"Prometheus HTTP failure: {error}") from error
