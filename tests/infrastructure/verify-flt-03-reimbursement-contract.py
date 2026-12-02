"""Mac gate: FLT-03 reimbursement payout stays DISABLED; accounting export only."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V41__reimbursement_claim_foundation.sql": [
        "CREATE TABLE fleet_reimbursement_policies",
        "CREATE TABLE fleet_reimbursement_claims",
        "automatic bank transfer stays DISABLED",
        "Accounting export is separate from payout",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/fleet/ReimbursementPayoutMode.java": [
        "enum ReimbursementPayoutMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/fleet/ReimbursementService.java": [
        "class ReimbursementService",
        "ReimbursementPayoutMode.DISABLED",
        "PAYOUT_MODE",
        "Reimbursement payout is DISABLED",
        "export accounting records only",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/ReimbursementStatusView.java": [
        "boolean payoutEnabled",
        "boolean accountingExportAllowed",
        "mode != ReimbursementPayoutMode.DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/FleetReimbursementClaimView.java": [
        "boolean payoutApplied",
        "false,",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/ReimbursementGraphQlController.java": [
        "reimbursementStatus",
        "exportReimbursementClaim",
        "Automatic bank/payroll payout stays DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "reimbursementStatus(organizationId: ID!): ReimbursementStatus!",
        "payoutEnabled: Boolean!",
        "Always false while ReimbursementPayoutMode is DISABLED",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/ReimbursementGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "payoutEnabled",
        "payoutApplied",
        "accountingExportAllowed",
        "isEqualTo(false)",
        "isEqualTo(true)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/fleet/ReimbursementServiceTests.java": [
        "class ReimbursementServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/ReimbursementMigrationTests.java": [
        "class ReimbursementMigrationTests",
    ],
    "apps/operator-web/src/lib/reimbursement-policy.ts": [
        'ReimbursementPayoutMode = "DISABLED"',
        'REIMBURSEMENT_PAYOUT_MODE: ReimbursementPayoutMode = "DISABLED"',
        "mayAutoPayoutReimbursement",
        "interpretReimbursementStatus",
    ],
    "apps/operator-web/src/lib/reimbursement-api.ts": [
        "getReimbursementSnapshot",
        "reimbursementStatus",
        "fleetReimbursementClaims",
    ],
    "apps/operator-web/src/lib/reimbursement-model.ts": [
        "buildReimbursementModel",
        "needs-fleet",
    ],
    "apps/operator-web/src/app/(operator)/reimbursements/page.tsx": [
        "getReimbursementSnapshot",
        "ReimbursementView",
    ],
    "apps/operator-web/src/components/fleets/reimbursement-view.tsx": [
        "ReimbursementView",
        "ReimbursementPayoutMode stays DISABLED",
    ],
    "apps/operator-web/tests/reimbursement-policy.test.mjs": [
        "reimbursement-policy",
        "gate interpretation refuses enabled payout echoes",
    ],
    "apps/operator-web/tests/reimbursement-model.test.mjs": [
        "needs-fleet when status loads without fleetId",
        "live claims keep payout disabled",
    ],
    "apps/operator-web/tests/reimbursement-components.test.mjs": [
        "ReimbursementView renders live claims with payout disabled banner",
    ],
    "docs/audit/verification/flt-03/01-reimbursement-foundation.md": [
        "ReimbursementPayoutMode.DISABLED",
        "V41__reimbursement_claim_foundation.sql",
    ],
    "docs/audit/verification/flt-03/03-reimbursement-graphql-surface.md": [
        "reimbursementStatus",
        "payoutApplied",
    ],
    "docs/audit/verification/flt-03/04-reimbursement-tip-regression.md": [
        "Tip SHA",
        "ReimbursementPayoutMode.DISABLED",
        "no live bank/payroll payouts",
    ],
    "docs/audit/verification/flt-03/05-operator-reimbursement-ui.md": [
        "reimbursementStatus",
        "fleetReimbursementClaims",
        "DISABLED",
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
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/ReimbursementGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("reimbursementStatus.payoutMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("reimbursementStatus.payoutEnabled").entity(Boolean.class).isEqualTo(false)',
        '.path("reimbursementStatus.accountingExportAllowed").entity(Boolean.class).isEqualTo(true)',
        '.path("exportReimbursementClaim.payoutApplied").entity(Boolean.class).isEqualTo(false)',
        '.path("approveReimbursementClaim.payoutApplied").entity(Boolean.class).isEqualTo(false)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/fleet/ReimbursementService.java"
    ).read_text(encoding="utf-8")
    if "PAYOUT_MODE = ReimbursementPayoutMode.DISABLED" not in service:
        errors.append("ReimbursementService.PAYOUT_MODE must stay DISABLED")

    readme = (root / "docs/audit/verification/flt-03/README.md").read_text(encoding="utf-8")
    for link in (
        "01-reimbursement-foundation.md",
        "02-jpa-reimbursement-store.md",
        "03-reimbursement-graphql-surface.md",
        "04-reimbursement-tip-regression.md",
        "05-operator-reimbursement-ui.md",
    ):
        if link not in readme:
            errors.append(f"flt-03/README.md: missing link to {link}")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"FLT-03 reimbursement contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("FLT-03 reimbursement tip contract OK (payout DISABLED; accounting export only).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
