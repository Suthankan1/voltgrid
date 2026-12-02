"""Mac gate: HOST-01 operator host portal UI stays finance-DISABLED; no uptime invention."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "apps/operator-web/src/lib/host-portal-policy.ts": [
        'HostFinanceViewMode = "DISABLED"',
        "mayShowHostFinanceViews",
        "mayClaimHostUptimePercent",
        "interpretHostPortalStatus",
        "return false",
    ],
    "apps/operator-web/src/lib/host-portal-api.ts": [
        "getHostPortalSnapshot",
        "hostPortalStatus",
        "hostOwnedSites",
    ],
    "apps/operator-web/src/lib/host-portal-model.ts": [
        "buildHostPortalModel",
        "uptimeClaimAllowedHonest",
    ],
    "apps/operator-web/src/app/(operator)/host-sites/page.tsx": [
        "getHostPortalSnapshot",
        "HostPortalView",
    ],
    "apps/operator-web/src/components/host/host-portal-view.tsx": [
        "HostPortalView",
        "HOST_FINANCE_DISABLED",
        "Finance views",
    ],
    "apps/operator-web/tests/host-portal-policy.test.mjs": [
        "host finance and uptime claims stay disabled in pilot",
        "gate interpretation refuses finance and uptime enablement echoes",
    ],
    "apps/operator-web/tests/host-portal-model.test.mjs": [
        "live sites ignore finance and uptime enablement echoes",
    ],
    "apps/operator-web/tests/host-portal-components.test.mjs": [
        "HostPortalView renders live sites with finance disabled banner",
    ],
    "docs/audit/verification/host-01/05-operator-host-portal-ui.md": [
        "hostPortalStatus",
        "hostOwnedSites",
        "DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "hostPortalStatus(organizationId: ID!): HostPortalStatus!",
        "hostOwnedSites(organizationId: ID!): [HostSiteOperationalSnapshot!]!",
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

    readme = root / "docs/audit/verification/host-01/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        if "05-operator-host-portal-ui.md" not in text:
            errors.append("host-01/README.md: missing link to 05-operator-host-portal-ui.md")
    else:
        errors.append("missing host-01/README.md")

    policy = root / "apps/operator-web/src/lib/host-portal-policy.ts"
    if policy.is_file():
        text = policy.read_text(encoding="utf-8")
        if 'HOST_FINANCE_VIEW_MODE: HostFinanceViewMode = "ENABLED"' in text:
            errors.append("host-portal-policy must keep HOST_FINANCE_VIEW_MODE DISABLED")
        if "mayClaimHostUptimePercent" in text and "return true" in text.split("mayClaimHostUptimePercent")[1][:120]:
            errors.append("mayClaimHostUptimePercent must stay false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"HOST-01 host portal UI contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "HOST-01 host portal UI tip contract OK "
        "(finance DISABLED; uptime claims never invented)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
