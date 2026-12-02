"""Mac gate: HOST-01 site-host portal stays finance/uptime fail-closed."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V34__site_host_assignment_foundation.sql": [
        "site_host_assignments",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/host/HostFinanceViewMode.java": [
        "enum HostFinanceViewMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/host/HostPortalQueryService.java": [
        "class HostPortalQueryService",
        "HostFinanceViewMode.DISABLED",
        "FINANCE_VIEW_MODE",
        "no invented revenue or uptime percentages",
        "HostFinanceDisabledException",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/infrastructure/persistence/jpa/JpaSiteHostAssignmentStore.java": [
        "class JpaSiteHostAssignmentStore",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/HostPortalStatusView.java": [
        "boolean uptimeClaimAllowed",
        "boolean financeViewsEnabled",
        "false,\n                false",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/HostPortalGraphQlController.java": [
        "hostPortalStatus",
        "hostOwnedSites",
        "hostOwnedSite",
        "hostFinanceView",
        "Finance views stay DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationGraphQlExceptionHandler.java": [
        "HOST_FINANCE_DISABLED",
        "HostFinanceDisabledException",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "hostPortalStatus(organizationId: ID!): HostPortalStatus!",
        "uptimeClaimAllowed: Boolean!",
        "financeViewMode stays DISABLED",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/HostPortalGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "uptimeClaimAllowed",
        "HOST_FINANCE_DISABLED",
        "isEqualTo(false)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/host/HostPortalQueryServiceTests.java": [
        "class HostPortalQueryServiceTests",
    ],
    "apps/operator-web/src/lib/host-portal-policy.ts": [
        'HostFinanceViewMode = "DISABLED"',
        'HOST_FINANCE_VIEW_MODE: HostFinanceViewMode = "DISABLED"',
        "mayClaimHostUptimePercent",
        "return false;",
    ],
    "apps/operator-web/tests/host-portal-policy.test.mjs": [
        "host-portal-policy",
    ],
    "docs/audit/verification/host-01/01-site-host-portal-foundation.md": [
        "HostFinanceViewMode.DISABLED",
        "SiteHostAssignmentService",
    ],
    "docs/audit/verification/host-01/02-jpa-site-host-assignment-store.md": [
        "JpaSiteHostAssignmentStore",
    ],
    "docs/audit/verification/host-01/03-host-portal-graphql-surface.md": [
        "hostPortalStatus",
        "HOST_FINANCE_DISABLED",
    ],
    "docs/audit/verification/host-01/04-site-host-tip-regression.md": [
        "Tip SHA",
        "HostFinanceViewMode.DISABLED",
        "uptimeClaimAllowed",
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
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/HostPortalStatusView.java"
    ).read_text(encoding="utf-8")
    if "false,\n                false\n        )" not in status:
        errors.append("HostPortalStatusView.current must keep uptimeClaimAllowed and financeViewsEnabled false")

    gql = (
        root
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/HostPortalGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("hostPortalStatus.financeViewMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("hostPortalStatus.uptimeClaimAllowed").entity(Boolean.class).isEqualTo(false)',
        '"HOST_FINANCE_DISABLED"',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    policy = (root / "apps/operator-web/src/lib/host-portal-policy.ts").read_text(encoding="utf-8")
    if 'HOST_FINANCE_VIEW_MODE: HostFinanceViewMode = "DISABLED"' not in policy:
        errors.append("operator host-portal-policy must keep finance DISABLED")
    if "mayClaimHostUptimePercent(): boolean {\n  // Pilot never invents uptime; freshness must be explicit from observations.\n  return false;\n}" not in policy and "return false;" not in policy:
        errors.append("mayClaimHostUptimePercent must return false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"HOST-01 site-host contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("HOST-01 site-host tip contract OK (finance/uptime gates DISABLED).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
