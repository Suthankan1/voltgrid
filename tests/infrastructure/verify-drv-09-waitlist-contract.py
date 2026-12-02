"""Mac gate: DRV-09 waitlist/queue ETA — GuaranteedStartTimeMode DISABLED (no live start promise)."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V45__waitlist_queue_foundation.sql": [
        "CREATE TABLE waitlist_entries",
        "start time is never guaranteed",
        "eta_uncertain BOOLEAN NOT NULL DEFAULT TRUE",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/waitlist/GuaranteedStartTimeMode.java": [
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/waitlist/WaitlistService.java": [
        "GUARANTEED_START_MODE = GuaranteedStartTimeMode.DISABLED",
        "MIN_ETA_SAMPLES",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/WaitlistStatusGateView.java": [
        "WaitlistService.GUARANTEED_START_MODE",
        "mode != GuaranteedStartTimeMode.DISABLED",
        "true",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/WaitlistGraphQlController.java": [
        "Guaranteed start stays DISABLED",
        "waitlistStatus",
        "joinWaitlist",
        "cancelWaitlistEntry",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "waitlistStatus(organizationId: ID!): WaitlistStatusGate!",
        "guaranteedStartTimeMode stays DISABLED — ETA is always uncertain; never a hard start promise",
        "Always false while GuaranteedStartTimeMode is DISABLED",
        "guaranteedStartClaimed: Boolean!",
    ],
    "apps/driver-web/src/lib/waitlist-policy.ts": [
        'export type GuaranteedStartTimeMode = "DISABLED"',
        "mayClaimGuaranteedStartTime",
        "etaIsUncertain",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/waitlist/WaitlistServiceTests.java": [
        "class WaitlistServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/WaitlistGraphQlControllerTests.java": [
        "class WaitlistGraphQlControllerTests",
    ],
    "apps/driver-web/tests/waitlist-policy.test.mjs": [
        "DISABLED",
    ],
    "docs/audit/verification/drv-09/01-waitlist-eta-foundation.md": [
        "GuaranteedStartTimeMode.DISABLED",
    ],
    "docs/audit/verification/drv-09/03-waitlist-graphql-surface.md": [
        "`GuaranteedStartTimeMode.DISABLED`",
        "`guaranteedStartClaimed` always false",
    ],
    "docs/audit/verification/drv-09/04-waitlist-tip-regression.md": [
        "Tip SHA",
        "GuaranteedStartTimeMode.DISABLED",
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
        / "services/station-service/src/main/java/com/voltgrid/station/application/waitlist/WaitlistService.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in service:
        errors.append("WaitlistService must not wire CommercialActivationGate")

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/WaitlistStatusGateView.java"
    ).read_text(encoding="utf-8")
    body = status.split("current()", 1)[-1]
    # guaranteedStartEnabled must derive from DISABLED comparison (false while DISABLED)
    if "true,\n                WaitlistService.MIN_ETA_SAMPLES" in body:
        errors.append("WaitlistStatusGateView must not hard-code guaranteedStartEnabled true")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"DRV-09 waitlist contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "DRV-09 waitlist tip contract OK "
        "(GuaranteedStart DISABLED; ETA uncertain; no live start promise)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
