"""Mac gate: FLT-02 corporate allowances stay settlement-DISABLED on tip.

Static checks only — no provider payout, live start wiring, OCPI, or commercial enablement.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V38__corporate_allowance_foundation.sql": [
        "CREATE TABLE fleet_allowance_rules",
        "operation_ref",
        "organization_id",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/infrastructure/persistence/jpa/JpaAllowanceStore.java": [
        "class JpaAllowanceStore",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/fleet/CorporateAllowanceService.java": [
        "SETTLEMENT_MODE = AllowanceSettlementMode.DISABLED",
        "public FleetAllowanceLedgerEntry reserve(",
        "public FleetAllowanceLedgerEntry consume(",
        "public FleetAllowanceLedgerEntry release(",
        "provider settlement must stay DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/CorporateAllowanceGraphQlController.java": [
        "public CorporateAllowanceStatusView corporateAllowanceStatus(",
        "public List<FleetAllowanceRuleView> fleetAllowanceRules(",
        "public FleetAllowanceAvailableView fleetAllowanceAvailable(",
        "public List<FleetAllowanceLedgerEntryView> fleetAllowanceLedger(",
        "public FleetAllowanceRuleView createFleetAllowanceRule(",
        "public FleetAllowanceLedgerEntryView reserveFleetAllowance(",
        "public FleetAllowanceLedgerEntryView consumeFleetAllowance(",
        "public FleetAllowanceLedgerEntryView releaseFleetAllowance(",
        "Permission.ORG_READ",
        "Permission.ORG_MANAGE",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "corporateAllowanceStatus(organizationId: ID!): CorporateAllowanceStatus!",
        "fleetAllowanceRules(organizationId: ID!, fleetId: ID!): [FleetAllowanceRule!]!",
        "fleetAllowanceAvailable(organizationId: ID!, ruleId: ID!): FleetAllowanceAvailable!",
        "fleetAllowanceLedger(organizationId: ID!, ruleId: ID!): [FleetAllowanceLedgerEntry!]!",
        "createFleetAllowanceRule(input: CreateFleetAllowanceRuleInput!): FleetAllowanceRule!",
        "reserveFleetAllowance(input: MutateFleetAllowanceInput!): FleetAllowanceLedgerEntry!",
        "consumeFleetAllowance(input: MutateFleetAllowanceInput!): FleetAllowanceLedgerEntry!",
        "releaseFleetAllowance(input: MutateFleetAllowanceInput!): FleetAllowanceLedgerEntry!",
    ],
    "apps/operator-web/src/lib/corporate-allowance-policy.ts": [
        'AllowanceSettlementMode = "DISABLED"',
        "ALLOWANCE_SETTLEMENT_MODE",
        "maySettleAllowanceWithProvider",
        "mayOverrideBudgetWithoutAudit",
        "interpretCorporateAllowanceStatus",
    ],
    "apps/operator-web/src/lib/corporate-allowance-api.ts": [
        "getCorporateAllowanceSnapshot",
        "corporateAllowanceStatus",
        "fleetAllowanceRules",
    ],
    "apps/operator-web/src/lib/corporate-allowance-model.ts": [
        "buildCorporateAllowanceModel",
        "needs-fleet",
    ],
    "apps/operator-web/src/app/(operator)/allowances/page.tsx": [
        "getCorporateAllowanceSnapshot",
        "CorporateAllowanceView",
    ],
    "apps/operator-web/src/components/fleets/corporate-allowance-view.tsx": [
        "CorporateAllowanceView",
        "AllowanceSettlementMode stays DISABLED",
    ],
    "apps/operator-web/tests/corporate-allowance-policy.test.mjs": [
        "ALLOWANCE_SETTLEMENT_MODE",
        "DISABLED",
        "maySettleAllowanceWithProvider",
        "gate interpretation refuses enabled settlement echoes",
    ],
    "apps/operator-web/tests/corporate-allowance-model.test.mjs": [
        "needs-fleet when status loads without fleetId",
        "live rules keep settlement disabled",
    ],
    "apps/operator-web/tests/corporate-allowance-components.test.mjs": [
        "CorporateAllowanceView renders live rules with settlement disabled banner",
    ],
    "docs/audit/verification/flt-02/05-operator-corporate-allowance-ui.md": [
        "corporateAllowanceStatus",
        "fleetAllowanceRules",
        "DISABLED",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/fleet/CorporateAllowanceServiceTests.java": [
        "class CorporateAllowanceServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/fleet/JpaAllowanceStoreIntegrationTests.java": [
        "class JpaAllowanceStoreIntegrationTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/CorporateAllowanceGraphQlControllerTests.java": [
        "class CorporateAllowanceGraphQlControllerTests",
    ],
    "docs/audit/verification/flt-02/01-corporate-allowance-foundation.md": [
        "AllowanceSettlementMode.DISABLED",
    ],
    "docs/audit/verification/flt-02/02-jpa-allowance-store.md": [
        "JpaAllowanceStore",
    ],
    "docs/audit/verification/flt-02/03-corporate-allowance-graphql-surface.md": [
        "corporateAllowanceStatus",
        "DISABLED",
    ],
    "docs/audit/verification/flt-02/04-corporate-allowance-tip-regression.md": [
        "Tip SHA",
        "22d55332",
        "DISABLED",
        "operationRef",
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

    readme = root / "docs/audit/verification/flt-02/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        for link in (
            "01-corporate-allowance-foundation.md",
            "02-jpa-allowance-store.md",
            "03-corporate-allowance-graphql-surface.md",
            "04-corporate-allowance-tip-regression.md",
            "05-operator-corporate-allowance-ui.md",
        ):
            if link not in text:
                errors.append(f"flt-02/README.md: missing link to {link}")
    else:
        errors.append("missing flt-02/README.md")

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/fleet/CorporateAllowanceService.java"
    )
    if service.is_file():
        text = service.read_text(encoding="utf-8")
        if "SETTLEMENT_MODE = AllowanceSettlementMode.ENABLED" in text:
            errors.append("CorporateAllowanceService: settlement must stay DISABLED")
        if "AllowanceSettlementMode.DISABLED" not in text:
            errors.append("CorporateAllowanceService: DISABLED settlement mode missing")

    policy = root / "apps/operator-web/src/lib/corporate-allowance-policy.ts"
    if policy.is_file():
        text = policy.read_text(encoding="utf-8")
        settle = text.find("maySettleAllowanceWithProvider")
        if settle >= 0 and "return true" in text[settle : settle + 160]:
            errors.append("corporate-allowance-policy.maySettleAllowanceWithProvider must remain false while DISABLED")
        override = text.find("mayOverrideBudgetWithoutAudit")
        if override >= 0 and "return true" in text[override : override + 120]:
            errors.append("corporate-allowance-policy.mayOverrideBudgetWithoutAudit must remain false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"FLT-02 corporate allowance contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("FLT-02 V38 + JpaAllowanceStore + GraphQL allowance anchors present.")
    print("Settlement stays DISABLED; reserve/consume/release remain local + idempotent.")
    print("Still not claimed: provider payout, live start wiring, OCPI, #42 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
