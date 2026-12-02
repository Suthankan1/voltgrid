"""Mac gate: VG-204 dual-context fencing + equal-timestamp causal fail-closed stay wired."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/application/StationConnectivityService.java": [
        "public boolean isGenerationActive(",
        "markOfflineIfGenerationMatches(",
        "findByIdForUpdate",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/ocpp/OcppWebSocketHandler.java": [
        "CONNECTION_GENERATION_ATTRIBUTE",
        "isGenerationActive(stationId, generation)",
        "Superseded by newer connection generation",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/ocpp/DualContextStationConnectionFencingIntegrationTests.java": [
        "class DualContextStationConnectionFencingIntegrationTests",
        "staleDisconnectOnPeerContextIsFencedAfterReconnect",
        "staleFrameOnPeerContextTerminatesSupersededSession",
        "sendCallOnPeerContextFailsWhenGenerationSuperseded",
        "isNotSameAs(instanceB)",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/projection/station/StationStatusProjectionEntity.java": [
        "Equal timestamps without a causal sequence are rejected",
        "sequenceNumber <= 0 && !statusChangedAt.isAfter(this.statusChangedAt)",
        "this.sequenceNumber > 0 && sequenceNumber <= this.sequenceNumber",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/projection/station/StationStatusProjectionEntityTests.java": [
        "shouldRejectEqualTimestampWithoutCausalSequence",
        "shouldAcceptEqualTimestampWhenCausalSequenceAdvances",
        "shouldRejectEqualTimestampArrivalOrderFlipsWithoutSequence",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/application/StationStatusCausalOrderingIntegrationTests.java": [
        "shouldPreventStaleProjectionOverwriteWhenEventsHaveEqualTimestampsButDistinctSequenceNumbers",
        "shouldUpdateProjectionWhenSequencesDeliveredInOrderWithEqualTimestamps",
    ],
    "docs/audit/verification/vg-204/05-dual-context-connection-fencing.md": [
        "DualContextStationConnectionFencingIntegrationTests",
    ],
    "docs/audit/verification/vg-204/16-equal-timestamp-unsequenced-fail-closed.md": [
        "StationStatusProjectionEntityTests",
        "BUG-010",
    ],
    "docs/audit/verification/vg-204/20-fencing-causal-tip-regression.md": [
        "Tip SHA",
        "DualContextStationConnectionFencingIntegrationTests",
        "StationStatusCausalOrderingIntegrationTests",
    ],
}

FORBIDDEN = {
    "services/operations-service/src/main/java/com/voltgrid/operations/projection/station/StationStatusProjectionEntity.java": [
        "statusChangedAt.isBefore(this.statusChangedAt)",  # legacy exclusive-before would allow equal-ts LWW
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

    for rel, snippets in FORBIDDEN.items():
        text = (root / rel).read_text(encoding="utf-8")
        for snippet in snippets:
            if snippet in text:
                errors.append(f"{rel}: forbidden equal-ts LWW signal `{snippet}`")

    # Tip handler may not yet include generation-gated process() (open TOCTOU #413).
    # Gate only the pre-process generation check already on tip.
    handler = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/ocpp/OcppWebSocketHandler.java"
    ).read_text(encoding="utf-8")
    if "registerConnection(stationId" not in handler:
        errors.append("OcppWebSocketHandler.java: missing registerConnection fencing bind")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-204 fencing/causal tip contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-204 dual-context fencing + equal-timestamp causal fail-closed contract OK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
