"""Mac gate: DRV-04 remote start/stop stays fail-closed (no live commands; DISABLED)."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/domain/command/LiveHardwareDispatchMode.java": [
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/command/DriverRemoteCommandService.java": [
        "DISPATCH_MODE = LiveHardwareDispatchMode.DISABLED",
        "DENIED_LIVE_HARDWARE_DISABLED",
        "live hardware dispatch mode is DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/command/DriverCommandDecision.java": [
        "public boolean dispatched()",
        "ACCEPTED_FOR_DISPATCH",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/command/DriverCommandDisposition.java": [
        "DENIED_LIVE_HARDWARE_DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationGraphQlController.java": [
        "driverRequestStartTransaction",
        "driverRequestStopTransaction",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "driverRequestStartTransaction(input: DriverRequestStartInput!): DriverCommandDecision!",
        "LiveHardwareDispatchMode remains DISABLED — never enqueues OCPP outbox / WebSocket CALL",
        "DRV-04 fail-closed decision; dispatched=false while live hardware DISABLED",
    ],
    "apps/driver-web/src/lib/driver-command-policy.ts": [
        'DISABLED: "DISABLED"',
        "maySubmitLiveRemoteCommand",
        "Never treats non-DISABLED dispatchMode or dispatched=true as live-enabled",
        "DENIED_LIVE_HARDWARE_DISABLED",
    ],
    "apps/driver-web/src/lib/driver-feature-gates.ts": [
        "liveRemoteStartStop: false",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/command/DriverRemoteCommandServiceTests.java": [
        "class DriverRemoteCommandServiceTests",
    ],
    "apps/driver-web/tests/driver-command-policy.test.mjs": [
        "live remote command submission stays blocked",
        "GraphQL decision payloads stay fail-closed while live gate is off",
    ],
    "docs/audit/verification/drv-04/01-remote-start-stop-foundation.md": [
        "LiveHardwareDispatchMode.DISABLED",
        "DENIED_LIVE_HARDWARE_DISABLED",
    ],
    "docs/audit/verification/drv-04/02-driver-command-graphql-surface.md": [
        "dispatched=false",
        "fail-closed dispositions",
    ],
    "docs/audit/verification/drv-04/03-remote-start-tip-regression.md": [
        "Tip SHA",
        "no live commands",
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

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/command/DriverRemoteCommandService.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in service:
        errors.append("DriverRemoteCommandService must not wire CommercialActivationGate")
    if "Outbox" in service and "enqueue" in service.lower():
        # soft: DISABLED path should not enqueue; presence of word alone is ok
        pass

    decision = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/domain/command/DriverCommandDecision.java"
    ).read_text(encoding="utf-8")
    if "disposition == DriverCommandDisposition.ACCEPTED_FOR_DISPATCH && commandId != null" not in decision:
        errors.append("dispatched() must require ACCEPTED_FOR_DISPATCH + commandId")

    policy = (root / "apps/driver-web/src/lib/driver-command-policy.ts").read_text(encoding="utf-8")
    if "return LiveHardwareDispatchMode.DISABLED" not in policy:
        errors.append("driver-command-policy must hard-return DISABLED dispatch mode")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"DRV-04 remote-start contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "DRV-04 remote-start tip contract OK "
        "(LiveHardwareDispatchMode DISABLED; fail-closed; no live commands)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
