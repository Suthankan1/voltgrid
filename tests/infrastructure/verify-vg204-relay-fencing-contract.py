"""Mac gate: VG-204 outbox relay fencing uses TX-scoped SKIP LOCKED claims (no durable leases)."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxEventRepository.java": [
        "findNextUnpublishedForUpdate",
        "FOR UPDATE OF e SKIP LOCKED",
        "LIMIT 1",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxRelayService.java": [
        "relayNext",
        "@Transactional",
        "markPublished",
        "Persistence failures after acknowledgement must roll back the claim",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxEventEntity.java": [
        "markPublished",
        "recordFailure",
        "publishedAt",
        "retryCount",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/messaging/outbox/OutboxMultiInstanceRelayOwnershipIntegrationTests.java": [
        "peerClaimsDifferentEventWhileOtherInstanceHoldsExclusiveRowLock",
        "concurrentIndependentRelaysPublishDistinctEventsWithoutSilentLoss",
        "peerRecoversCommittedEventAfterSiblingAckThenDatabaseRollback",
        "shuttingDownInstanceReleasesLocksSoPeerCanClaim",
    ],
    "docs/audit/verification/vg-204/04-multi-instance-relay-ownership.md": [
        "FOR UPDATE SKIP LOCKED",
        "OutboxMultiInstanceRelayOwnershipIntegrationTests",
    ],
}

FORBIDDEN_IN_ENTITY = (
    "lease_owner",
    "leaseOwner",
    "lease_until",
    "leaseUntil",
    "lease_token",
    "leaseToken",
)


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

    entity = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxEventEntity.java"
    ).read_text(encoding="utf-8")
    for needle in FORBIDDEN_IN_ENTITY:
        if needle in entity:
            errors.append(
                f"OutboxEventEntity unexpectedly contains durable lease field `{needle}` "
                "(ENG-204-03 fencing is TX-scoped SKIP LOCKED, not durable leases)"
            )

    v9 = root / "services/station-service/src/main/resources/db/migration/V9__create_outbox_events.sql"
    if v9.is_file():
        schema = v9.read_text(encoding="utf-8").lower()
        for needle in ("lease_owner", "lease_until", "lease_token"):
            if needle in schema:
                errors.append(f"V9 outbox schema unexpectedly defines `{needle}`")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-204 relay fencing contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "VG-204 relay fencing contract OK "
        "(TX-scoped SKIP LOCKED claim; no durable lease columns; multi-instance ownership IT present)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
