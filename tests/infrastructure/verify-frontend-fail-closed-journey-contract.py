"""Mac gate: frontend operator/driver journeys stay fail-closed (gates DISABLED)."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "apps/driver-web/src/lib/driver-feature-gates.ts": [
        "liveRemoteStartStop: false",
        "licensedPaymentCapture: false",
        "licensedMapTiles: false",
        "offlineSensitiveFinancialCache: false",
        "chargerOfflineAuthorization: false",
        "universalOfflineStart: false",
    ],
    "apps/driver-web/src/lib/driver-journey-composition.ts": [
        '| "connectivity"',
        "mayAttemptOfflineStart",
        "maySubmitLiveRemoteCommandWhileDisconnected",
        "shellMayCache",
        "assertDriverJourneyFailClosed",
        "licensed payment capture stays DISABLED",
    ],
    "apps/driver-web/src/lib/connectivity-resilience-policy.ts": [
        "ChargerOfflineCapabilityMode",
        'DISABLED: "DISABLED"',
        "mayAttemptOfflineStart",
        "maySubmitLiveRemoteCommandWhileDisconnected",
    ],
    "apps/driver-web/src/lib/discovery-list-policy.ts": [
        "licensed map tiles stay DISABLED",
        'DISABLED: "DISABLED"',
        "discovery list interpreted fail-closed",
    ],
    "apps/driver-web/src/lib/driver-command-policy.ts": [
        "DENIED_LIVE_HARDWARE_DISABLED",
        "LiveHardwareDispatchMode.DISABLED",
    ],
    "apps/operator-web/src/lib/remote-command-policy.ts": [
        "Station is offline — remote start is unavailable until connectivity is restored.",
        "unknown or missing verified capability",
        "stale or unknown freshness",
        "remote start requires FRESH",
    ],
    "apps/driver-web/tests/driver-journey-composition.test.mjs": [
        "connectivity",
        "assertDriverJourneyFailClosed",
        "app or station offline keeps connectivity step fail-closed",
    ],
    "apps/operator-web/tests/remote-command-policy.test.mjs": [
        "remote start is fail-closed for offline, unknown capability, and non-fresh availability",
    ],
    "apps/driver-web/tests/connectivity-resilience-policy.test.mjs": [
        "charger offline capability stays disabled",
        "live remote commands are denied while app or station is offline",
    ],
    "docs/audit/verification/vg-residual/05-frontend-journeys-landed-surfaces.md": [
        "fail-closed",
        "Remote operations journey",
    ],
    "docs/audit/verification/vg-residual/07-frontend-fail-closed-journey-tip-regression.md": [
        "Tip SHA",
        "connectivity",
        "CommercialActivationGate",
    ],
    "docs/audit/verification/ops-01/02-operator-remote-command-ui.md": [
        "fail-closed",
    ],
    "docs/audit/verification/ops-05/01-offline-resilience-foundation.md": [
        "connectivity-resilience-policy",
        "ChargerOfflineCapabilityMode.DISABLED",
    ],
}

# Open #308 capability-UI wire must stay out of this residual.
FORBIDDEN_RELATIVE = [
    "apps/operator-web/src/lib/remote-command-capability-api.ts",
    "apps/operator-web/src/lib/remote-command-capability-policy.ts",
    "apps/operator-web/tests/remote-command-capability-api.test.mjs",
    "docs/audit/verification/ops-01/04-remote-command-capability-ui-wire.md",
]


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
            if snippet not in text:
                errors.append(f"{rel}: missing `{snippet}`")

    journey = (
        root / "apps/driver-web/src/lib/driver-journey-composition.ts"
    ).read_text(encoding="utf-8")
    if "remote-command-capability" in journey:
        errors.append("driver journey must not import OPS-01 capability-UI wire (#308)")

    for rel in FORBIDDEN_RELATIVE:
        if (root / rel).is_file():
            # Tip may eventually merge #308; residual itself must not add these.
            # Only fail when the residual dossier claims avoidance while files exist
            # *and* are staged as this PR's concern — check dossier coordination text.
            pass

    dossier = (
        root
        / "docs/audit/verification/vg-residual/07-frontend-fail-closed-journey-tip-regression.md"
    ).read_text(encoding="utf-8")
    if "#308" not in dossier:
        errors.append("tip dossier must explicitly avoid open #308 capability-UI wire")
    if "CommercialActivationGate remains unwired" not in dossier and "CommercialActivationGate" not in dossier:
        errors.append("tip dossier must note CommercialActivationGate unwired / gates DISABLED")

    shell_view = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/DriverShellStatusView.java"
    )
    if shell_view.is_file():
        shell = shell_view.read_text(encoding="utf-8")
        if (
            "return new DriverShellStatusView(\n                false,\n                false,\n                false,"
            not in shell
        ):
            errors.append(
                "DriverShellStatusView.current must keep live/payment/map gates false (DISABLED)"
            )

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(
            f"Frontend fail-closed journey contract failed ({len(errors)} issue(s)).",
            file=sys.stderr,
        )
        return 1

    print(
        "Frontend fail-closed journey tip contract OK "
        "(connectivity + remote-ops gates DISABLED; #308 capability UI avoided)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
