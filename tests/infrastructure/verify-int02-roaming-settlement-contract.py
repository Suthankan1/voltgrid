"""Mac gate: INT-02 roaming settlement stays DISABLED (sandbox CDR only).

Static checks only — no live partner settlement, export, OCPI sync, or payments.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V55__roaming_settlement_foundation.sql": [
        "CREATE TABLE roaming_cdr_reconcile_records",
        "live_settlement_authorized",
        "chk_rcr_live_gate",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/infrastructure/persistence/jpa/JpaRoamingStore.java": [
        "class JpaRoamingStore",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/roaming/RoamingSettlementService.java": [
        "SETTLEMENT_MODE = RoamingSettlementMode.DISABLED",
        "return RoamingExportMode.DISABLED",
        "public RoamingCdrReconcileRecord reconcileSandboxCdr(",
        "Roaming settlement is DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/RoamingSettlementGraphQlController.java": [
        "public RoamingSettlementStatusView roamingSettlementStatus(",
        "public List<RoamingCdrReconcileRecordView> roamingCdrReconcileRecords(",
        "public RoamingCdrReconcileRecordView roamingCdrReconcileRecord(",
        "public RoamingCdrReconcileRecordView reconcileSandboxRoamingCdr(",
        "Permission.ORG_READ",
        "Permission.ORG_MANAGE",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "roamingSettlementStatus(organizationId: ID!): RoamingSettlementStatus!",
        "roamingCdrReconcileRecords(organizationId: ID!): [RoamingCdrReconcileRecord!]!",
        "roamingCdrReconcileRecord(organizationId: ID!, reconcileId: ID!): RoamingCdrReconcileRecord",
        "reconcileSandboxRoamingCdr(input: ReconcileSandboxRoamingCdrInput!): RoamingCdrReconcileRecord!",
    ],
    "apps/operator-web/src/lib/roaming-settlement-policy.ts": [
        'RoamingSettlementMode = "DISABLED"',
        "ROAMING_SETTLEMENT_MODE",
        "maySettleLiveWithPartner",
        "mayExportOrPayPartner",
        "return false",
    ],
    "apps/operator-web/tests/roaming-settlement-policy.test.mjs": [
        "ROAMING_SETTLEMENT_MODE",
        "DISABLED",
        "maySettleLiveWithPartner",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/roaming/RoamingSettlementServiceTests.java": [
        "class RoamingSettlementServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/roaming/JpaRoamingStoreIntegrationTests.java": [
        "class JpaRoamingStoreIntegrationTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/RoamingSettlementGraphQlControllerTests.java": [
        "class RoamingSettlementGraphQlControllerTests",
    ],
    "docs/audit/verification/int-02/01-roaming-settlement-foundation.md": [
        "RoamingSettlementMode.DISABLED",
    ],
    "docs/audit/verification/int-02/02-jpa-roaming-store.md": [
        "JpaRoamingStore",
    ],
    "docs/audit/verification/int-02/03-roaming-settlement-graphql-surface.md": [
        "roamingSettlementStatus",
        "DISABLED",
    ],
    "docs/audit/verification/int-02/04-roaming-settlement-tip-regression.md": [
        "Tip SHA",
        "22d55332",
        "DISABLED",
        "sandbox",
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

    readme = root / "docs/audit/verification/int-02/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        for link in (
            "01-roaming-settlement-foundation.md",
            "02-jpa-roaming-store.md",
            "03-roaming-settlement-graphql-surface.md",
            "04-roaming-settlement-tip-regression.md",
        ):
            if link not in text:
                errors.append(f"int-02/README.md: missing link to {link}")
    else:
        errors.append("missing int-02/README.md")

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/roaming/RoamingSettlementService.java"
    )
    if service.is_file():
        text = service.read_text(encoding="utf-8")
        if "SETTLEMENT_MODE = RoamingSettlementMode.ENABLED" in text:
            errors.append("RoamingSettlementService: settlement must stay DISABLED")
        if "RoamingExportMode.DISABLED" not in text:
            errors.append("RoamingSettlementService: export mode must stay DISABLED")

    policy = root / "apps/operator-web/src/lib/roaming-settlement-policy.ts"
    if policy.is_file():
        text = policy.read_text(encoding="utf-8")
        settle = text.find("maySettleLiveWithPartner")
        if settle >= 0 and "return true" in text[settle : settle + 160]:
            errors.append("roaming-settlement-policy.maySettleLiveWithPartner must remain false while DISABLED")
        export_fn = text.find("mayExportOrPayPartner")
        if export_fn >= 0 and "return true" in text[export_fn : export_fn + 120]:
            errors.append("roaming-settlement-policy.mayExportOrPayPartner must remain false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"INT-02 roaming settlement contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("INT-02 V55 + JpaRoamingStore + sandbox GraphQL anchors present.")
    print("Settlement+export stay DISABLED; sandbox CDR reconcile only.")
    print("Still not claimed: live partner settlement, OCPI sync, #46 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
