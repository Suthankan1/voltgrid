"""Mac gate: VG-204 DLT fail-closed + cross-tenant receipt rollback contract."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/operations-service/src/main/java/com/voltgrid/operations/config/KafkaConsumerErrorConfiguration.java": [
        "setFailIfSendResultIsError(",
        "true",
        "addNotRetryableExceptions(",
        "IllegalArgumentException.class",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/ProjectingStationStatusChangedHandler.java": [
        "cross-tenant",
        "throw new IllegalArgumentException(",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/messaging/consumer/StationStatusDeadLetterUnavailableE2EIntegrationTests.java": [
        "shouldBlockPartitionUntilDeadLetterPublishSucceeds",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/messaging/consumer/StationStatusTenantReceiptIntegrityE2EIntegrationTests.java": [
        "class StationStatusTenantReceiptIntegrityE2EIntegrationTests",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/application/ProjectingStationStatusChangedHandlerIntegrationTests.java": [
        "shouldRejectCrossTenantUpdateWithoutCommittingReceipt",
    ],
    "docs/audit/verification/vg-204/11-dlt-unavailable-and-tenant-receipt-integrity.md": [
        "setFailIfSendResultIsError(true)",
    ],
    "docs/audit/verification/vg-204/12-dlt-unavailable-tip-regression.md": [
        "Tip SHA",
    ],
}

FORBIDDEN = {
    "services/operations-service/src/main/java/com/voltgrid/operations/config/KafkaConsumerErrorConfiguration.java": [
        "setFailIfSendResultIsError(\n                false",
        "setFailIfSendResultIsError(false)",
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
                errors.append(f"{rel}: forbidden `{snippet}`")

    # Ensure true appears shortly after setFailIfSendResultIsError call.
    cfg = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/config/KafkaConsumerErrorConfiguration.java"
    ).read_text(encoding="utf-8")
    idx = cfg.find("setFailIfSendResultIsError(")
    if idx < 0 or "true" not in cfg[idx : idx + 80]:
        errors.append("KafkaConsumerErrorConfiguration: FailIfSendResultIsError must be true")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-204 DLT/receipt contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-204 DLT fail-closed + cross-tenant receipt rollback contract OK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
