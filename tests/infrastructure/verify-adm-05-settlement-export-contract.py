"""Mac gate: ADM-05 settlement export stays local; roaming export DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V39__settlement_export_foundation.sql": [
        "CREATE TABLE settlement_period_snapshots",
        "never invent revenue",
        "Roaming partner export stays DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/settlement/RoamingExportMode.java": [
        "enum RoamingExportMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/settlement/SettlementExportService.java": [
        "class SettlementExportService",
        "RoamingExportMode.DISABLED",
        "ROAMING_EXPORT_MODE",
        "MAX_EXPORT_ROWS",
        "RoamingExportDisabledException",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/SettlementExportStatusView.java": [
        "boolean roamingExportEnabled",
        "mode != RoamingExportMode.DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/SettlementExportGraphQlController.java": [
        "settlementExportStatus",
        "exportSettlementCsv",
        "Roaming partner export stays DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "settlementExportStatus(organizationId: ID!): SettlementExportStatus!",
        "roamingExportMode stays DISABLED",
        "roamingExportEnabled: Boolean!",
        "ROAMING_PARTNER stays rejected",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/SettlementExportGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "roamingExportEnabled",
        "ROAMING_EXPORT_DISABLED",
        "isEqualTo(false)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/settlement/SettlementExportServiceTests.java": [
        "class SettlementExportServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/SettlementExportMigrationTests.java": [
        "class SettlementExportMigrationTests",
    ],
    "apps/operator-web/src/lib/settlement-export-policy.ts": [
        'RoamingExportMode = "DISABLED"',
        'ROAMING_EXPORT_MODE: RoamingExportMode = "DISABLED"',
        "mayExportRoamingPartnerSettlement",
        "mayInventMissingRevenue",
        "csvSafeCell",
    ],
    "apps/operator-web/tests/settlement-export-policy.test.mjs": [
        "settlement-export-policy",
    ],
    "docs/audit/verification/adm-05/01-settlement-export-foundation.md": [
        "RoamingExportMode.DISABLED",
        "V39__settlement_export_foundation.sql",
    ],
    "docs/audit/verification/adm-05/03-settlement-export-graphql-surface.md": [
        "settlementExportStatus",
        "RoamingExportMode.DISABLED",
    ],
    "docs/audit/verification/adm-05/04-settlement-export-tip-regression.md": [
        "Tip SHA",
        "RoamingExportMode.DISABLED",
        "never invent missing revenue",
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
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/SettlementExportGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("settlementExportStatus.roamingExportMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("settlementExportStatus.roamingExportEnabled").entity(Boolean.class).isEqualTo(false)',
        '"ROAMING_EXPORT_DISABLED"',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/SettlementExportStatusView.java"
    ).read_text(encoding="utf-8")
    if "mode != RoamingExportMode.DISABLED" not in status:
        errors.append("SettlementExportStatusView must gate roamingExportEnabled on DISABLED")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"ADM-05 settlement export contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("ADM-05 settlement export tip contract OK (roaming export DISABLED; no invented revenue).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
