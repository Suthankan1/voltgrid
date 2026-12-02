"""Mac gate: OPS-03 notifications stay local-capture; paid providers DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/operations-service/src/main/resources/db/migration/V9__notification_outbox_foundation.sql": [
        "CREATE TABLE notification_preferences",
        "CREATE TABLE notification_outbox",
        "Paid email/SMS/push providers remain disabled",
        "local capture only",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/domain/notification/PaidMessagingProviderMode.java": [
        "enum PaidMessagingProviderMode",
        "DISABLED",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/domain/notification/NotificationDeliveryStatus.java": [
        "SENT_LOCAL",
        "sandbox capture only",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/notification/NotificationDispatchService.java": [
        "class NotificationDispatchService",
        "PaidMessagingProviderMode.DISABLED",
        "PAID_PROVIDER_MODE",
        "paid providers must stay DISABLED",
        "SENT_LOCAL",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/notification/LocalCaptureNotificationAdapter.java": [
        "class LocalCaptureNotificationAdapter",
        "never calls paid providers",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/NotificationProviderStatusView.java": [
        "boolean paidProviderEnabled",
        "boolean remoteDeliveryClaimAllowed",
        "false,\n                false",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/NotificationOutboxEntryView.java": [
        "boolean remoteDeliveryClaimed",
        "false,\n                NotificationDispatchService.PAID_PROVIDER_MODE.name()",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/NotificationGraphQlController.java": [
        "notificationProviderStatus",
        "notificationOutbox",
        "dispatchNotification",
        "PaidMessagingProviderMode stays DISABLED",
    ],
    "services/operations-service/src/main/resources/graphql/schema.graphqls": [
        "notificationProviderStatus(organizationId: String): NotificationProviderStatus!",
        "paidProviderMode stays DISABLED",
        "remoteDeliveryClaimed: Boolean!",
        "SENT_LOCAL is sandbox capture only",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/api/graphql/NotificationGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "remoteDeliveryClaimAllowed",
        "remoteDeliveryClaimed",
        'isEqualTo("SENT_LOCAL")',
        "isEqualTo(false)",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/application/notification/NotificationDispatchServiceTests.java": [
        "class NotificationDispatchServiceTests",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/persistence/NotificationOutboxMigrationTests.java": [
        "class NotificationOutboxMigrationTests",
    ],
    "docs/audit/verification/ops-03/01-notifications-foundation.md": [
        "PaidMessagingProviderMode.DISABLED",
        "SENT_LOCAL",
    ],
    "docs/audit/verification/ops-03/03-notification-graphql-surface.md": [
        "notificationProviderStatus",
        "remoteDeliveryClaimed",
    ],
    "docs/audit/verification/ops-03/04-notifications-tip-regression.md": [
        "Tip SHA",
        "PaidMessagingProviderMode.DISABLED",
        "SENT_LOCAL",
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

    gql = (
        root
        / "services/operations-service/src/test/java/com/voltgrid/operations/api/graphql/NotificationGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("notificationProviderStatus.paidProviderMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("notificationProviderStatus.paidProviderEnabled").entity(Boolean.class).isEqualTo(false)',
        '.path("notificationProviderStatus.remoteDeliveryClaimAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("dispatchNotification.remoteDeliveryClaimed").entity(Boolean.class).isEqualTo(false)',
        '.path("dispatchNotification.status").entity(String.class).isEqualTo("SENT_LOCAL")',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    status = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/NotificationProviderStatusView.java"
    ).read_text(encoding="utf-8")
    if "false,\n                false\n        )" not in status:
        errors.append("NotificationProviderStatusView.current must keep both gates false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"OPS-03 notifications contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("OPS-03 notifications tip contract OK (paid providers DISABLED; SENT_LOCAL sandbox only).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
