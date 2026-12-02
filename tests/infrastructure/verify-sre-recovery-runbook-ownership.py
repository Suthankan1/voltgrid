"""Mac gate: VG-207 SRE recovery runbook ownership inventory.

Asserts checked-in recovery runbook docs, alert catalogue hooks, quarantine
replay control-plane symbol, certificate lifecycle headings, local Alertmanager
null-receiver binding, and OPS-03 paid-messaging DISABLED.

Does not start long-lived stacks, page humans, or claim production rota delivery.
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

REQUIRED_DOCS = (
    "docs/audit/verification/vg-207/03-service-down-alert-recovery.md",
    "docs/audit/verification/vg-207/05-alert-notification-route-ownership.md",
    "docs/audit/verification/vg-207/06-local-alertmanager-null-receiver.md",
    "docs/audit/verification/vg-207/07-sli-candidate-inventory.md",
    "docs/audit/verification/vg-207/08-sre-recovery-runbook-ownership.md",
    "docs/audit/verification/vg-204/02-distributed-reliability-ordering-and-fencing.md",
    "docs/audit/verification/vg-203/02-transport-encryption-and-network-boundaries.md",
    "docs/adr/0011-transport-encryption-and-network-boundaries.md",
    "docs/local-demo.md",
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
    errors: list[str] = []

    for rel in REQUIRED_DOCS:
        path = root / rel
        if not path.is_file():
            errors.append(f"missing required doc: {rel}")

    quarantine_doc = (
        root
        / "docs/audit/verification/vg-204/02-distributed-reliability-ordering-and-fencing.md"
    )
    if quarantine_doc.is_file():
        text = quarantine_doc.read_text(encoding="utf-8")
        if "Operational Runbook: Quarantined Event Inspection & Replay" not in text:
            errors.append(
                "vg-204/02-…: missing Operational Runbook: Quarantined Event Inspection & Replay"
            )

    cert_doc = (
        root
        / "docs/audit/verification/vg-203/02-transport-encryption-and-network-boundaries.md"
    )
    if cert_doc.is_file():
        text = cert_doc.read_text(encoding="utf-8")
        if "## Certificate and Secret Lifecycle Runbook" not in text:
            errors.append("vg-203/02-…: missing Certificate and Secret Lifecycle Runbook heading")

    adr = root / "docs/adr/0011-transport-encryption-and-network-boundaries.md"
    if adr.is_file():
        text = adr.read_text(encoding="utf-8")
        if "Certificate Lifecycle and Rotation Runbook" not in text:
            errors.append("ADR 0011: missing Certificate Lifecycle and Rotation Runbook")

    inventory = root / "docs/audit/verification/vg-207/08-sre-recovery-runbook-ownership.md"
    if inventory.is_file():
        text = inventory.read_text(encoding="utf-8")
        for needle in (
            "ServiceDown",
            "StationQuarantinedEventsDetected",
            "requeueQuarantinedOutboxEvent",
            "local-null",
            "paid messaging",
            "DISABLED",
        ):
            if needle not in text:
                errors.append(f"08-… inventory missing expected token: {needle}")

    graphql_hits = list(
        (root / "services").rglob("*GraphQlController.java")
    ) + list((root / "services").rglob("*GraphqlController.java"))
    if not any(
        "requeueQuarantinedOutboxEvent" in path.read_text(encoding="utf-8")
        for path in graphql_hits
        if path.is_file()
    ):
        errors.append("requeueQuarantinedOutboxEvent missing from GraphQL controllers")

    alerts_path = root / "observability" / "local" / "alerts.yml"
    alerts = parse_alert_severities(alerts_path.read_text(encoding="utf-8"))
    for name, severity in EXPECTED_ALERTS.items():
        if alerts.get(name) != severity:
            errors.append(
                f"alerts.yml: expected {name} severity={severity}, got {alerts.get(name)!r}"
            )

    compose = (root / "observability" / "local" / "compose.yaml").read_text(encoding="utf-8")
    if "127.0.0.1:9093:9093" not in compose and '"127.0.0.1:9093:9093"' not in compose:
        # accept either quoted or bare bind
        if "127.0.0.1:9093" not in compose:
            errors.append("compose.yaml: Alertmanager must bind loopback 127.0.0.1:9093")

    am = (root / "observability" / "local" / "alertmanager.yml").read_text(encoding="utf-8")
    if "local-null" not in am:
        errors.append("alertmanager.yml: missing local-null receiver")

    dispatch = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/application/notification/NotificationDispatchService.java"
    )
    dispatch_text = dispatch.read_text(encoding="utf-8")
    if "PAID_PROVIDER_MODE = PaidMessagingProviderMode.DISABLED" not in dispatch_text:
        errors.append("NotificationDispatchService: PAID_PROVIDER_MODE must stay DISABLED")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(
            f"SRE recovery runbook ownership inventory failed ({len(errors)} issue(s)).",
            file=sys.stderr,
        )
        return 1

    print(f"Recovery runbook docs present ({len(REQUIRED_DOCS)} paths).")
    print(f"Alert → runbook catalogue wired ({len(EXPECTED_ALERTS)} alerts).")
    print("Quarantine replay control-plane + cert lifecycle headings present.")
    print("Still not claimed: production rota, paid paging, measured SLOs.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
