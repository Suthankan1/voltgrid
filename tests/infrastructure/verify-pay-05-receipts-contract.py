"""Mac gate: PAY-05 session receipts stay UNSETTLED; payment capture DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V31__session_receipt_foundation.sql": [
        "CREATE TABLE session_receipts",
        "Payment capture / licensed gateway remain disabled",
        "Do not label UNSETTLED rows as paid invoices",
        "payment_status",
        "currency = 'LKR'",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/receipt/ReceiptPaymentStatus.java": [
        "UNSETTLED",
        "SETTLED",
        "must not be inferred",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/receipt/SessionReceipt.java": [
        "Do not label UNSETTLED receipts as paid invoices",
        "isPaidInvoiceClaim()",
        "ReceiptPaymentStatus.SETTLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/receipt/SessionReceiptIssuanceService.java": [
        "class SessionReceiptIssuanceService",
        "ReceiptPaymentStatus.UNSETTLED",
        "must not be labeled paid invoices",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/SessionReceiptView.java": [
        "boolean paidInvoiceClaim",
        "boolean paymentCaptureEnabled",
        "receipt.isPaidInvoiceClaim()",
        "false\n        );",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/SessionReceiptGraphQlController.java": [
        "sessionReceipt",
        "issueSessionReceipt",
        "Licensed payment capture stays DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "sessionReceipt(organizationId: ID!, receiptId: ID!): SessionReceipt!",
        "issueSessionReceipt(input: IssueSessionReceiptInput!): SessionReceipt!",
        "paymentCaptureEnabled remains false",
        "UNSETTLED receipts are never paid invoices",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/SessionReceiptGraphQlControllerTests.java": [
        'isEqualTo("UNSETTLED")',
        "paidInvoiceClaim",
        "paymentCaptureEnabled",
        "isEqualTo(false)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/receipt/SessionReceiptIssuanceServiceTests.java": [
        "class SessionReceiptIssuanceServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/SessionReceiptMigrationTests.java": [
        "class SessionReceiptMigrationTests",
    ],
    "docs/audit/verification/pay-05/01-session-receipt-foundation.md": [
        "V31__session_receipt_foundation.sql",
        "UNSETTLED",
    ],
    "docs/audit/verification/pay-05/02-session-receipt-graphql-surface.md": [
        "paymentCaptureEnabled",
        "issueSessionReceipt",
    ],
    "docs/audit/verification/pay-05/03-session-receipt-tip-regression.md": [
        "Tip SHA",
        "paymentCaptureEnabled",
        "no live payments",
    ],
    "docs/audit/verification/pay-05/04-session-receipt-download-ux.md": [
        "sessionReceipt",
        "UNSETTLED",
        "not a paid invoice",
        "paymentCaptureEnabled",
    ],
    "apps/operator-web/src/lib/session-receipt-policy.ts": [
        "mayCaptureLicensedPayment",
        "interpretSessionReceiptGate",
        "paymentCaptureEnabled: false",
        "paidInvoiceClaim: false",
    ],
    "apps/operator-web/src/lib/session-receipt-api.ts": [
        "getOperatorSessionReceipt",
        "sessionReceipt",
    ],
    "apps/operator-web/src/components/sessions/session-receipt-panel.tsx": [
        "paymentCaptureEnabled",
        "Session receipt",
    ],
    "apps/operator-web/src/app/(operator)/stations/[stationId]/sessions/[sessionId]/page.tsx": [
        "getOperatorSessionReceipt",
        "receiptId",
    ],
    "apps/operator-web/tests/session-receipt-policy.test.mjs": [
        "receipt gates refuse capture and unsettled paid-invoice echoes",
    ],
    "docs/audit/verification/pay-05/05-operator-session-receipt-ui.md": [
        "paymentCaptureEnabled",
        "UNSETTLED/PENDING",
    ],
    "apps/driver-web/src/lib/session-receipt-download.ts": [
        "unsettled-estimate-record",
        "paidInvoiceClaim: false",
        "paymentCaptureEnabled: false",
        "Refusing paid-invoice claim",
    ],
    "apps/driver-web/src/lib/session-receipt-api.ts": [
        "getSessionReceipt",
        "downloadSessionReceiptJson",
        "downloadSessionReceiptText",
        "sessionReceipt: driverSessionReceipt(organizationId: $organizationId, receiptId: $receiptId)",
    ],
    "apps/driver-web/tests/session-receipt-download.test.mjs": [
        "UNSETTLED receipt downloads as estimate record, never paid invoice",
        "refuses paidInvoiceClaim payloads while capture stays disabled",
    ],
    "apps/driver-web/tests/session-receipt-api.test.mjs": [
        "fetches sessionReceipt and builds download artifact",
    ],
    "apps/driver-web/src/lib/session-receipt-download-actions.ts": [
        "downloadSessionReceiptAction",
        "not a paid invoice",
    ],
    "apps/driver-web/src/components/history/session-receipt-download-controls.tsx": [
        "Download JSON",
        "Download text",
        "not a paid invoice",
    ],
    "apps/driver-web/src/app/history/page.tsx": [
        "SessionReceiptDownloadControls",
        "not a paid invoice",
    ],
    "apps/driver-web/src/lib/driver-chrome-model.ts": [
        "canDownloadReceipt",
        "downloadWithholdReason",
        "Paid-invoice claim download refused",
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

    view = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/SessionReceiptView.java"
    ).read_text(encoding="utf-8")
    if "false\n        );" not in view:
        errors.append("SessionReceiptView.from must hard-code paymentCaptureEnabled=false")

    gql = (
        root
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/SessionReceiptGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("sessionReceipt.paymentStatus").entity(String.class).isEqualTo("UNSETTLED")',
        '.path("sessionReceipt.paidInvoiceClaim").entity(Boolean.class).isEqualTo(false)',
        '.path("sessionReceipt.paymentCaptureEnabled").entity(Boolean.class).isEqualTo(false)',
        '.path("issueSessionReceipt.paymentCaptureEnabled").entity(Boolean.class).isEqualTo(false)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"PAY-05 receipts contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("PAY-05 session receipt tip contract OK (UNSETTLED; payment capture DISABLED; no live payments).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
