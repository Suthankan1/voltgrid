"""Mac gate: PAY-06 refunds — ProviderPayoutStatus DISABLED; no live refunds/payouts."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V32__refund_reconciliation_foundation.sql": [
        "CREATE TABLE financial_ledger_entries",
        "CREATE TABLE refund_requests",
        "no real funds",
        "provider_payout_status VARCHAR(32) NOT NULL DEFAULT 'DISABLED'",
        "CHECK (provider_payout_status IN ('DISABLED', 'PENDING', 'SENT', 'FAILED'))",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/refund/ProviderPayoutStatus.java": [
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/refund/RefundRequestService.java": [
        "Provider payout remains DISABLED (no real funds)",
        "ProviderPayoutStatus.DISABLED.name()",
        "return ProviderPayoutStatus.DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/RefundProviderStatusView.java": [
        "ProviderPayoutStatus.DISABLED.name()",
        "false",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/RefundRequestView.java": [
        "boolean fundsTransferred",
        "refund.providerPayoutStatus() != ProviderPayoutStatus.DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/RefundGraphQlController.java": [
        "Local APPROVED_LOCAL refunds never claim provider payout while DISABLED",
        "requestRefund",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "refundProviderStatus(organizationId: ID!): RefundProviderStatus!",
        "requestRefund(input: RequestRefundInput!): RefundRequest!",
        "providerPayoutStatus stays DISABLED — local refunds never move real funds",
        "Always false while provider payout DISABLED",
        "fundsTransferred: Boolean!",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/refund/RefundRequestServiceTests.java": [
        "class RefundRequestServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/RefundGraphQlControllerTests.java": [
        "class RefundGraphQlControllerTests",
    ],
    "docs/audit/verification/pay-06/01-refund-reconciliation-foundation.md": [
        "provider_payout_status=DISABLED",
        "no real funds",
    ],
    "docs/audit/verification/pay-06/02-refund-graphql-surface.md": [
        "providerPayoutStatus` stays `DISABLED`",
        "fundsTransferred` stays false",
    ],
    "docs/audit/verification/pay-06/03-refunds-tip-regression.md": [
        "Tip SHA",
        "no live refunds",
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

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/RefundProviderStatusView.java"
    ).read_text(encoding="utf-8")
    body = status.split("current()", 1)[-1]
    if "true" in body:
        errors.append("RefundProviderStatusView.current must keep providerPayoutEnabled false")

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/refund/RefundRequestService.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in service:
        errors.append("RefundRequestService must not wire CommercialActivationGate")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"PAY-06 refunds contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "PAY-06 refunds tip contract OK "
        "(ProviderPayoutStatus DISABLED; fundsTransferred false; no live payouts)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
