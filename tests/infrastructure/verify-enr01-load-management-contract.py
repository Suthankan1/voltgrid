"""Mac gate: ENR-01 load management stays dynamic-DISABLED (no live grid/V2G).

Static checks only — no remote SetChargingProfile, live grid dispatch, or V2G activation.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V43__site_load_management_foundation.sql": [
        "CREATE TABLE site_import_limits",
        "site_static_load_allocations",
        "organization_id",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/infrastructure/persistence/jpa/JpaLoadManagementStore.java": [
        "class JpaLoadManagementStore",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/load/LoadManagementService.java": [
        "DYNAMIC_MODE = DynamicLoadControlMode.DISABLED",
        "Dynamic load control is DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/LoadManagementGraphQlController.java": [
        "public LoadManagementStatusView loadManagementStatus(",
        "public SiteImportLimitView siteImportLimit(",
        "public List<StaticLoadAllocationView> siteStaticLoadAllocations(",
        "public Integer siteRemainingImportAmps(",
        "public SiteImportLimitView publishSiteImportLimit(",
        "public StaticLoadAllocationView allocateStaticLoad(",
        "Permission.ORG_READ",
        "Permission.ORG_MANAGE",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "loadManagementStatus(organizationId: ID!): LoadManagementStatus!",
        "siteImportLimit(organizationId: ID!, siteId: ID!): SiteImportLimit",
        "siteStaticLoadAllocations(organizationId: ID!, siteId: ID!): [StaticLoadAllocation!]!",
        "siteRemainingImportAmps(organizationId: ID!, siteId: ID!): Int",
        "publishSiteImportLimit(input: PublishSiteImportLimitInput!): SiteImportLimit!",
        "allocateStaticLoad(input: AllocateStaticLoadInput!): StaticLoadAllocation!",
    ],
    "apps/operator-web/src/lib/load-management-policy.ts": [
        'DynamicLoadControlMode = "DISABLED"',
        "DYNAMIC_LOAD_CONTROL_MODE",
        "mayDispatchDynamicProfile",
    ],
    "apps/operator-web/tests/load-management-policy.test.mjs": [
        "DYNAMIC_LOAD_CONTROL_MODE",
        "DISABLED",
        "mayDispatchDynamicProfile",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/load/LoadManagementServiceTests.java": [
        "class LoadManagementServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/load/JpaLoadManagementStoreIntegrationTests.java": [
        "class JpaLoadManagementStoreIntegrationTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/LoadManagementGraphQlControllerTests.java": [
        "class LoadManagementGraphQlControllerTests",
    ],
    "docs/audit/verification/enr-01/01-load-management-foundation.md": [
        "DynamicLoadControlMode.DISABLED",
    ],
    "docs/audit/verification/enr-01/02-jpa-load-management-store.md": [
        "JpaLoadManagementStore",
    ],
    "docs/audit/verification/enr-01/03-load-management-graphql-surface.md": [
        "loadManagementStatus",
        "DISABLED",
    ],
    "docs/audit/verification/enr-01/04-load-management-tip-regression.md": [
        "Tip SHA",
        "07751620",
        "DISABLED",
        "no live grid",
        "V2G",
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

    readme = root / "docs/audit/verification/enr-01/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        for link in (
            "01-load-management-foundation.md",
            "02-jpa-load-management-store.md",
            "03-load-management-graphql-surface.md",
            "04-load-management-tip-regression.md",
        ):
            if link not in text:
                errors.append(f"enr-01/README.md: missing link to {link}")
    else:
        errors.append("missing enr-01/README.md")

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/load/LoadManagementService.java"
    )
    if service.is_file():
        text = service.read_text(encoding="utf-8")
        if "DYNAMIC_MODE = DynamicLoadControlMode.ENABLED" in text:
            errors.append("LoadManagementService: dynamic mode must stay DISABLED")
        if "DynamicLoadControlMode.DISABLED" not in text:
            errors.append("LoadManagementService: DISABLED dynamic mode missing")

    policy = root / "apps/operator-web/src/lib/load-management-policy.ts"
    if policy.is_file():
        text = policy.read_text(encoding="utf-8")
        dispatch = text.find("mayDispatchDynamicProfile")
        if dispatch >= 0 and "return true" in text[dispatch : dispatch + 160]:
            errors.append("load-management-policy.mayDispatchDynamicProfile must remain false while DISABLED")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"ENR-01 load management contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("ENR-01 V43 + JpaLoadManagementStore + GraphQL static load anchors present.")
    print("Dynamic control stays DISABLED; no live grid/V2G claim.")
    print("Still not claimed: remote SetChargingProfile, electrical sign-off, #57 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
