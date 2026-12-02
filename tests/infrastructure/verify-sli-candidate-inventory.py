"""Mac gate: VG-207 SLI candidate instruments exist in main sources + alert hooks.

Does not scrape live Prometheus or claim measured field SLOs under load.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

# Micrometer names as registered in Java (dot form).
MICROMETER_CANDIDATES = (
    "voltgrid.authorization.decisions",
    "voltgrid.authorization.duration",
    "voltgrid.operations.projection.applied",
    "voltgrid.operations.projection.lag_seconds",
    "voltgrid.ocpp.active_connections",
    "voltgrid.ocpp.messages.received",
    "voltgrid.ocpp.handshake_failures",
    "voltgrid.transaction.duration",
    "voltgrid.outbox.unpublished",
    "voltgrid.outbox.quarantined",
)

# Prometheus alert expr metric → required presence in alerts.yml
ALERT_METRICS = {
    "ServiceDown": "up",
    "StationRelayLagHigh": "voltgrid_outbox_unpublished",
    "StationQuarantinedEventsDetected": "voltgrid_outbox_quarantined",
    "OcppHandshakeFailureRateHigh": "voltgrid_ocpp_handshake_failures_total",
    "OperationsProjectionLagHigh": "voltgrid_operations_projection_lag_seconds",
}


def collect_main_java(root: Path) -> str:
    chunks: list[str] = []
    for service in ("authorization-service", "operations-service", "station-service"):
        main = root / "services" / service / "src" / "main"
        if not main.is_dir():
            continue
        for path in main.rglob("*.java"):
            chunks.append(path.read_text(encoding="utf-8"))
    return "\n".join(chunks)


def parse_alert_bodies(alerts_text: str) -> dict[str, str]:
    bodies: dict[str, str] = {}
    current: str | None = None
    buf: list[str] = []
    for line in alerts_text.splitlines():
        alert_match = re.match(r"\s+- alert:\s+(\S+)\s*$", line)
        if alert_match:
            if current is not None:
                bodies[current] = "\n".join(buf)
            current = alert_match.group(1)
            buf = []
            continue
        if current is not None:
            buf.append(line)
    if current is not None:
        bodies[current] = "\n".join(buf)
    return bodies


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    java = collect_main_java(root)
    alerts_path = root / "observability" / "local" / "alerts.yml"
    alerts_text = alerts_path.read_text(encoding="utf-8")
    alert_bodies = parse_alert_bodies(alerts_text)

    errors: list[str] = []

    for name in MICROMETER_CANDIDATES:
        if f'"{name}"' not in java:
            errors.append(f"missing Micrometer registration in main sources: {name}")

    for alert, metric in ALERT_METRICS.items():
        body = alert_bodies.get(alert)
        if body is None:
            errors.append(f"alerts.yml: missing alert {alert}")
            continue
        if metric not in body:
            errors.append(f"alerts.yml: {alert} must reference metric `{metric}`")

    # Cardinality smell: forbid obvious high-cardinality tag keys on voltgrid meters.
    forbidden = re.findall(
        r'meterRegistry\.(?:counter|timer|gauge)\(\s*"voltgrid\.[^"]+"\s*,\s*"(token|rfid|transactionId|stationId)"',
        java,
    )
    if forbidden:
        errors.append(f"high-cardinality meter tags detected: {sorted(set(forbidden))}")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"SLI candidate inventory failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(f"SLI candidates present ({len(MICROMETER_CANDIDATES)} Micrometer names).")
    print(f"Local alert hooks wired ({len(ALERT_METRICS)} alerts).")
    print("Still not claimed: measured field SLOs, load campaigns, production paging.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
