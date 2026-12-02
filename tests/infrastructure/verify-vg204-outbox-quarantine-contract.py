"""Mac gate: VG-204 outbox backoff / quarantine / authorized replay contract."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxEventRepository.java": [
        "AND e.retry_count < 5",
        "FOR UPDATE OF e SKIP LOCKED",
        "AND retry_count >= 5",
        "resetQuarantinedEvent",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxQuarantineReplayService.java": [
        "OUTBOX_EVENT_REQUEUED",
        "OUTBOX_REQUEUE_DENIED",
        "requeueQuarantinedEvent",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "requeueQuarantinedOutboxEvent(eventId: ID!): Boolean!",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/messaging/outbox/OutboxScheduledBackoffIntegrationTests.java": [
        "class OutboxScheduledBackoffIntegrationTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/messaging/outbox/OutboxQuarantineReplayIntegrationTests.java": [
        "OUTBOX_EVENT_REQUEUED",
        "OUTBOX_REQUEUE_DENIED",
    ],
    "docs/audit/verification/vg-204/10-outbox-retry-quarantine-replay.md": [
        "OutboxScheduledBackoffIntegrationTests",
        "OutboxQuarantineReplayIntegrationTests",
    ],
    "docs/audit/verification/vg-204/13-outbox-retry-quarantine-tip-regression.md": [
        "Tip SHA",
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

    claim = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxEventRepository.java"
    ).read_text(encoding="utf-8")
    if "retry_count < 5" not in claim or "retry_count >= 5" not in claim:
        errors.append("OutboxEventRepository: quarantine threshold retry_count 5 contract missing")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-204 outbox quarantine contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-204 outbox backoff/quarantine/replay contract OK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
