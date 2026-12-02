"""Mac gate: VG-204 same-aggregate outbox head-of-claim ordering contract."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxEventRepository.java": [
        "findNextUnpublishedForUpdate",
        "AND NOT EXISTS (",
        "earlier.aggregate_id = e.aggregate_id",
        "FOR UPDATE OF e SKIP LOCKED",
    ],
    "services/station-service/src/main/resources/db/migration/V57__outbox_same_aggregate_claim_ordering.sql": [
        "idx_outbox_events_aggregate_unpublished",
        "aggregate_id, created_at, id",
        "WHERE published_at IS NULL",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/messaging/outbox/OutboxSameAggregateOrderingIntegrationTests.java": [
        "shouldNotClaimLaterSameAggregateEventWhileEarlierSiblingIsLocked",
        "shouldBlockSameAggregateSuccessorWhileEarlierHeadIsQuarantined",
    ],
    "docs/adr/0017-same-aggregate-outbox-claim-ordering.md": [
        "Same-Aggregate Outbox Claim Ordering",
        "BUG-006",
        "FOR UPDATE SKIP LOCKED",
    ],
    "docs/audit/verification/vg-204/08-same-aggregate-outbox-claim-ordering.md": [
        "NOT EXISTS",
        "OutboxSameAggregateOrderingIntegrationTests",
    ],
    "docs/audit/verification/vg-204/14-same-aggregate-outbox-ordering-tip-regression.md": [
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

    repo = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/messaging/outbox/OutboxEventRepository.java"
    ).read_text(encoding="utf-8")
    claim = repo.find("findNextUnpublishedForUpdate")
    if claim < 0:
        errors.append("OutboxEventRepository: findNextUnpublishedForUpdate missing")
    else:
        window = repo[max(0, claim - 1200) : claim]
        for needle in ("NOT EXISTS", "aggregate_id", "SKIP LOCKED"):
            if needle not in window:
                errors.append(
                    f"OutboxEventRepository claim SQL missing `{needle}` near findNextUnpublishedForUpdate"
                )

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-204 same-aggregate ordering contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-204 same-aggregate head-of-claim + SKIP LOCKED contract OK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
