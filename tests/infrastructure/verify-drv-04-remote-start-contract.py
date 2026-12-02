"""Mac gate: DRV-04 remote start/stop — production DISABLED; SIMULATOR sandbox path only."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/domain/command/LiveHardwareDispatchMode.java": [
        "DISABLED",
        "SIMULATOR",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/command/DriverRemoteCommandService.java": [
        "DISPATCH_MODE = LiveHardwareDispatchMode.DISABLED",
        "DENIED_LIVE_HARDWARE_DISABLED",
        "live hardware dispatch mode is DISABLED",
        "LiveHardwareDispatchMode.SIMULATOR",
        "RemoteStationCommandService",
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
        "Sandbox SIMULATOR may enqueue onto the OPS-01 durable path",
    ],
    "apps/driver-web/src/lib/driver-command-policy.ts": [
        'DISABLED: "DISABLED"',
        'SIMULATOR: "SIMULATOR"',
        "maySubmitLiveRemoteCommand",
        "Never treats non-DISABLED dispatchMode or dispatched=true as live-enabled",
        "DENIED_LIVE_HARDWARE_DISABLED",
        "mayObserveAsSimulatorSuccess",
    ],
    "apps/driver-web/src/lib/driver-command-api.ts": [
        "driverRequestStartTransaction",
        "driverRequestStopTransaction",
        "evaluateDriverStartTransaction",
        "evaluateDriverStopTransaction",
    ],
    "apps/driver-web/src/lib/driver-command-model.ts": [
        "buildDriverCommandChromeModel",
        "presentDriverCommandDecision",
        "mayObserveAsLive: false",
        "CommercialActivationGate stays unwired",
    ],
    "apps/driver-web/src/lib/driver-command-actions.ts": [
        "evaluateDriverStartAction",
        "evaluateDriverStopAction",
        "maySubmitLiveRemoteCommand",
    ],
    "apps/driver-web/src/components/session/simulator-command-panel.tsx": [
        "Evaluate start (sandbox path)",
        "Evaluate stop (sandbox path)",
        "mayObserveAsLive",
        "mayObserveAsSimulator",
    ],
    "apps/driver-web/src/app/session/page.tsx": [
        "SimulatorCommandPanel",
        "buildDriverCommandChromeModel",
    ],
    "apps/driver-web/src/lib/driver-feature-gates.ts": [
        "liveRemoteStartStop: false",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/command/DriverRemoteCommandServiceTests.java": [
        "class DriverRemoteCommandServiceTests",
        "startAcceptsSimulatorDispatchWhenEligible",
        "startDeniesLiveHardwareWhenOtherwiseEligibleAndDisabled",
    ],
    "apps/driver-web/tests/driver-command-policy.test.mjs": [
        "live remote command submission stays blocked",
        "GraphQL decision payloads stay fail-closed while live gate is off",
        "SIMULATOR ACCEPTED may be observed as sandbox success without live claim",
    ],
    "apps/driver-web/tests/driver-command-model.test.mjs": [
        "command chrome keeps live submit blocked",
        "SIMULATOR ACCEPTED presents sandbox observe without live claim",
        "suspicious LIVE/ENABLED ACCEPTED is refused as DISABLED",
    ],
    "docs/audit/verification/drv-04/05-driver-simulator-command-chrome.md": [
        "SIMULATOR",
        "mayObserveAsLive",
        "CommercialActivationGate",
        "a3ddb449",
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
    "docs/audit/verification/drv-04/04-simulator-product-dispatch.md": [
        "SIMULATOR",
        "ACCEPTED_FOR_DISPATCH",
        "OPS-01",
        "no physical LIVE",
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
    if "LiveHardwareDispatchMode.LIVE" in service:
        errors.append("DriverRemoteCommandService must not introduce LIVE mode")

    enum_src = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/domain/command/LiveHardwareDispatchMode.java"
    ).read_text(encoding="utf-8")
    enum_body = enum_src.split("{", 1)[-1].split("}", 1)[0]
    if "LIVE" in enum_body:
        errors.append("LiveHardwareDispatchMode must not include LIVE")


    decision = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/domain/command/DriverCommandDecision.java"
    ).read_text(encoding="utf-8")
    if "disposition == DriverCommandDisposition.ACCEPTED_FOR_DISPATCH && commandId != null" not in decision:
        errors.append("dispatched() must require ACCEPTED_FOR_DISPATCH + commandId")

    policy = (root / "apps/driver-web/src/lib/driver-command-policy.ts").read_text(encoding="utf-8")
    if "return LiveHardwareDispatchMode.DISABLED" not in policy:
        errors.append("driver-command-policy must hard-return DISABLED dispatch mode for production client gate")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"DRV-04 remote-start contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "DRV-04 remote-start contract OK "
        "(production DISABLED; SIMULATOR sandbox path; no LIVE hardware)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
