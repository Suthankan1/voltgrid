"""Mac gate: DRV-05 live session — Accepted≠charging / Observed; payment DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/domain/session/LiveSessionTransportMode.java": [
        "POLL_ONLY",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/session/LiveSessionPaymentDisplayMode.java": [
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/session/DeliveredEnergyStatus.java": [
        "Never invent a confirmed zero when status is not KNOWN",
        "KNOWN",
        "UNKNOWN",
        "UNCERTAIN",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/session/DriverLiveSessionProjectionService.java": [
        "TRANSPORT_MODE = LiveSessionTransportMode.POLL_ONLY",
        "PAYMENT_DISPLAY_MODE =",
        "LiveSessionPaymentDisplayMode.DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "driverLiveSession(",
        "paymentDisplayMode stays DISABLED",
        "transportMode is POLL_ONLY",
    ],
    "apps/driver-web/src/lib/live-session-policy.ts": [
        'POLL_ONLY: "POLL_ONLY"',
        'DISABLED: "DISABLED"',
        "mayShowPaymentSuccess",
        "acceptedCommandImpliesCharging",
        "observedMeasurementImpliesChargingOrPayment",
        "session.status.observed",
        "mayShowSettledCost: false",
    ],
    "apps/driver-web/tests/live-session-policy.test.mjs": [
        "Accepted≠charging and Observed≠payment/charging claims while gates DISABLED",
        "interpretLiveSessionSnapshot stays fail-closed",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/session/DriverLiveSessionProjectionServiceTests.java": [
        "class DriverLiveSessionProjectionServiceTests",
    ],
    "docs/audit/verification/drv-05/01-live-session-foundation.md": [
        "LiveSessionPaymentDisplayMode.DISABLED",
        "POLL_ONLY",
    ],
    "docs/audit/verification/drv-05/02-live-session-graphql-surface.md": [
        "paymentDisplayMode=DISABLED",
        "transportMode=POLL_ONLY",
    ],
    "docs/audit/verification/drv-05/03-live-session-tip-regression.md": [
        "Tip SHA",
        "Accepted≠charging",
        "Observed",
        "CommercialActivationGate",
    ],
    "docs/audit/verification/drv-05/04-live-session-poll-ui-wire.md": [
        "driverLiveSession",
        "poll-only",
        "Accepted≠charging",
        "Observed≠payment",
        "Payment display stays **DISABLED**",
    ],
    "apps/driver-web/src/lib/live-session-api.ts": [
        "getDriverLiveSession",
        "driverLiveSession(",
        "poll-only",
    ],
    "apps/driver-web/src/app/session/page.tsx": [
        "getDriverLiveSession",
        "Accepted≠charging",
        "Observed≠payment",
    ],
    "apps/driver-web/src/lib/driver-chrome-model.ts": [
        "paymentSuccessAllowed",
        "acceptedImpliesCharging",
        "Settlement estimate withheld",
    ],
    "apps/driver-web/tests/live-session-api.test.mjs": [
        "fetches poll-only driverLiveSession without payment success claims",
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

    policy = (root / "apps/driver-web/src/lib/live-session-policy.ts").read_text(encoding="utf-8")
    if "export function acceptedCommandImpliesCharging(): boolean {\n  return false;\n}" not in policy:
        errors.append("acceptedCommandImpliesCharging must hard-return false")

    projection = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/session/DriverLiveSessionProjectionService.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in projection:
        errors.append("DriverLiveSessionProjectionService must not wire CommercialActivationGate")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"DRV-05 live-session contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "DRV-05 live-session tip contract OK "
        "(POLL_ONLY; payment DISABLED; Accepted≠charging; Observed≠payment)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
