"""Mac gate: VG-205 restore/replay boot + retention fail-closed defaults."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/application.properties": [
        "voltgrid.data-retention.enabled=${DATA_RETENTION_ENABLED:false}",
        "voltgrid.data-retention.purge-enabled=${DATA_RETENTION_PURGE_ENABLED:false}",
        "voltgrid.kafka.outbox.relay-enabled=${OUTBOX_RELAY_ENABLED:false}",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/StationDataRetentionScheduler.java": [
        'name = "voltgrid.data-retention.enabled"',
        'havingValue = "true"',
        "${voltgrid.data-retention.purge-enabled:false}",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxRelayScheduler.java": [
        "class OutboxRelayScheduler",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/messaging/outbox/OutboxRestoreReplayBootIntegrationTests.java": [
        "class OutboxRestoreReplayBootIntegrationTests",
        "restoredUnpublishedOutboxIsPublishedOnScheduledBoot",
        "--voltgrid.kafka.outbox.relay-enabled=",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/StationDataRetentionSchedulerDisabledByDefaultTests.java": [
        "class StationDataRetentionSchedulerDisabledByDefaultTests",
    ],
    "docs/audit/verification/vg-205/10-restore-replay-boot-and-retention-safety.md": [
        "OutboxRestoreReplayBootIntegrationTests",
        "purge-enabled",
    ],
    "docs/audit/verification/vg-205/15-restore-replay-boot-tip-regression.md": [
        "Tip SHA",
        "OutboxRestoreReplayBootIntegrationTests",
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

    props = (
        root / "services/station-service/src/main/resources/application.properties"
    ).read_text(encoding="utf-8")
    if "DATA_RETENTION_ENABLED:true" in props or "DATA_RETENTION_PURGE_ENABLED:true" in props:
        errors.append("application.properties: retention must default false (not true)")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-205 restore/replay contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-205 restore/replay boot + retention fail-closed contract OK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
