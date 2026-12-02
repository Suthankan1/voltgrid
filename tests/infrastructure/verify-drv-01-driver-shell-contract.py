"""Mac gate: DRV-01 driver PWA shell — live start/stop, payment, map tiles DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "apps/driver-web/src/lib/driver-feature-gates.ts": [
        "liveRemoteStartStop: false",
        "licensedPaymentCapture: false",
        "licensedMapTiles: false",
        "offlineSensitiveFinancialCache: false",
        "assertLiveActionsDisabled",
    ],
    "apps/driver-web/src/lib/driver-shell-status-policy.ts": [
        "liveRemoteStartStop",
        "DISABLED",
    ],
    "apps/driver-web/src/lib/driver-shell-status-api.ts": [
        "driverShellStatus",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/DriverShellStatusView.java": [
        "All live/payment/map/offline-finance gates stay false",
        "false,\n                false,\n                false,\n                false,\n                false,\n                false,\n                false,\n                true",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/DriverShellGraphQlController.java": [
        "driverShellStatus",
        "DriverShellStatusView.current()",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "driverShellStatus(organizationId: ID!): DriverShellStatus!",
        "liveRemoteStartStop: Boolean!",
        "shellRoutesDocumented: Boolean!",
    ],
    "apps/driver-web/tests/driver-shell-foundation.test.mjs": [
        'isFeatureEnabled("liveRemoteStartStop"), false',
        'isFeatureEnabled("licensedPaymentCapture"), false',
        'isFeatureEnabled("licensedMapTiles"), false',
    ],
    "apps/driver-web/tests/driver-shell-status-policy.test.mjs": [
        "DISABLED",
        "liveCapabilitiesEnabled, false",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/DriverShellGraphQlControllerTests.java": [
        "class DriverShellGraphQlControllerTests",
    ],
    "docs/audit/verification/drv-01/01-driver-pwa-shell-foundation.md": [
        "live remote start/stop, licensed payment capture, map tiles, sensitive financial offline cache all **false**",
    ],
    "docs/audit/verification/drv-01/03-driver-shell-graphql-surface.md": [
        "live start/stop, payment, map tiles DISABLED",
    ],
    "docs/audit/verification/drv-01/04-driver-shell-tip-regression.md": [
        "Tip SHA",
        "liveRemoteStartStop",
        "CommercialActivationGate",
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
            if snippet not in text:
                errors.append(f"{rel}: missing `{snippet}`")

    view = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/DriverShellStatusView.java"
    ).read_text(encoding="utf-8")
    body = view.split("current()", 1)[-1]
    if "true,\n                true" in body:
        errors.append("DriverShellStatusView must keep live/payment/map gates false")

    gates = (root / "apps/driver-web/src/lib/driver-feature-gates.ts").read_text(encoding="utf-8")
    if "CommercialActivationGate" in gates:
        errors.append("driver-feature-gates must not wire CommercialActivationGate")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"DRV-01 driver shell contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "DRV-01 driver shell tip contract OK "
        "(live start/stop, payment, map tiles DISABLED; shell routes documented)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
