"""Mac gate: VG-208 core live-WS + scheduled dispatch tip contracts stay wired."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/application/StationCommandService.java": [
        "Ignoring late CALL_RESULT for command",
        "Ignoring late CALL_ERROR for command",
        "command.setStatus(CommandStatus.OBSERVED)",
        "CommandStatus.TIMED_OUT",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/StationCommandDispatchRelay.java": [
        "AuthorizationClient missing while required-for-remote-start",
        "public boolean recoverNext()",
        "CommandStatus.UNCERTAIN",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/StationCommandDispatchScheduler.java": [
        "class StationCommandDispatchScheduler",
        'name = "voltgrid.station.command-dispatch.recovery-enabled"',
        "relay.recoverNext()",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/ocpp/OcppMessageProcessor.java": [
        "FormatViolation",
        "INACTIVE_TOKEN",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/ocpp/OcppWebSocketSimulatorAuth01RevocationIntegrationTests.java": [
        "class OcppWebSocketSimulatorAuth01RevocationIntegrationTests",
        "inactiveTokenRejectsBeforeLiveWebSocketCall",
        "revokedTokenOnRetryDoesNotSendLiveWebSocketCall",
        "lateAcceptedAfterAuthRevokeRejectIsIgnoredOverLiveWebSocket",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/ocpp/OcppWebSocketSimulatorObservedLifecycleIntegrationTests.java": [
        "class OcppWebSocketSimulatorObservedLifecycleIntegrationTests",
        "acceptedCallResultIsNotObservedUntilMatchingTransactionEvent",
        "stopAcceptedCallResultIsNotObservedUntilMatchingEndedTransactionEvent",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/ocpp/OcppWebSocketSimulatorMalformedOversizeIntegrationTests.java": [
        "class OcppWebSocketSimulatorMalformedOversizeIntegrationTests",
        "malformedJsonClosesSessionWithoutCreatingCommands",
        "formatViolationCallErrorKeepsSessionOpen",
        "oversizeTextMessageClosesSessionWithoutCreatingCommands",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/ocpp/DualContextStationCommandDispatchScheduledDrainIntegrationTests.java": [
        "class DualContextStationCommandDispatchScheduledDrainIntegrationTests",
        "independentlyScheduledContextsDrainRecoverableCommandOnce",
        "isNotSameAs(instanceB.getBean(StationCommandDispatchRelay.class))",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/ocpp/DualContextStationCommandDispatchScheduledPeerDeathIntegrationTests.java": [
        "class DualContextStationCommandDispatchScheduledPeerDeathIntegrationTests",
        "survivingSchedulerDrainsRecoverableCommandAfterPeerContextDies",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/ocpp/OcppWebSocketSimulatorPendingLateAcceptedIntegrationTests.java": [
        "class OcppWebSocketSimulatorPendingLateAcceptedIntegrationTests",
        "acceptedWhilePendingBecomesAcceptedWithoutObservation",
        "duplicateLateAcceptedAfterAcceptedIsIgnoredOverLiveWebSocket",
        "staleAcceptedForTimedOutCommandDoesNotDisturbNewPending",
    ],
    "docs/audit/verification/vg-208/17-simulator-observed-lifecycle.md": [
        "OcppWebSocketSimulatorObservedLifecycleIntegrationTests",
    ],
    "docs/audit/verification/vg-208/18-simulator-malformed-oversize-matrix.md": [
        "OcppWebSocketSimulatorMalformedOversizeIntegrationTests",
    ],
    "docs/audit/verification/vg-208/19-scheduled-dispatch-drain-dual-context.md": [
        "DualContextStationCommandDispatchScheduledDrainIntegrationTests",
    ],
    "docs/audit/verification/vg-208/20-simulator-auth-revoke-retry-matrix.md": [
        "OcppWebSocketSimulatorAuth01RevocationIntegrationTests",
    ],
    "docs/audit/verification/vg-208/21-scheduled-dispatch-peer-death-drain.md": [
        "DualContextStationCommandDispatchScheduledPeerDeathIntegrationTests",
    ],
    "docs/audit/verification/vg-208/23-simulator-pending-late-accepted-matrix.md": [
        "OcppWebSocketSimulatorPendingLateAcceptedIntegrationTests",
    ],
    "docs/audit/verification/vg-208/25-core-simulator-tip-regression.md": [
        "Tip SHA",
        "OcppWebSocketSimulatorAuth01RevocationIntegrationTests",
        "DualContextStationCommandDispatchScheduledPeerDeathIntegrationTests",
        "OcppWebSocketSimulatorPendingLateAcceptedIntegrationTests",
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

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-208 simulator tip contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-208 core live-WS + scheduled drain tip contract OK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
