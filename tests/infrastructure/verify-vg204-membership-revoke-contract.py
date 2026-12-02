"""Mac gate: VG-204 multi-instance membership revoke stays DB-backed (no cache)."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/application/security/TenantAuthorizationService.java": [
        "membershipRepository.findByOrganizationIdAndUserId(organizationId, user.userId())",
        'filter(membership -> "ACTIVE".equals(membership.getStatus()))',
    ],
    "services/station-service/src/main/java/com/voltgrid/station/infrastructure/persistence/jpa/OrganizationMembershipJpaRepository.java": [
        "findByOrganizationIdAndUserId(String organizationId, String userId)",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationGraphQlController.java": [
        "public boolean revokeMember(",
        'membership.setStatus("REVOKED")',
        "public OrganizationMembershipEntity updateMemberRole(",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/security/DualContextMembershipRevocationIntegrationTests.java": [
        "class DualContextMembershipRevocationIntegrationTests",
        "revokeOnInstanceADeniesSameTokenOnInstanceB",
        "downgradeOnInstanceAIsVisibleOnInstanceBWithoutRestart",
        "isNotSameAs(instanceB)",
    ],
    "docs/audit/verification/vg-204/06-multi-instance-membership-revocation.md": [
        "DualContextMembershipRevocationIntegrationTests",
    ],
    "docs/audit/verification/vg-204/15-multi-instance-membership-revoke-tip-regression.md": [
        "Tip SHA",
        "DualContextMembershipRevocationIntegrationTests",
    ],
}

FORBIDDEN = {
    "services/station-service/src/main/java/com/voltgrid/station/application/security/TenantAuthorizationService.java": [
        "@Cacheable",
        "ConcurrentHashMap",
        "MembershipCache",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/infrastructure/persistence/jpa/OrganizationMembershipJpaRepository.java": [
        "@Cacheable",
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

    for rel, snippets in FORBIDDEN.items():
        text = (root / rel).read_text(encoding="utf-8")
        for snippet in snippets:
            if snippet in text:
                errors.append(f"{rel}: forbidden membership-cache signal `{snippet}`")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-204 membership revoke contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-204 multi-instance membership revoke (DB-backed, dual-context) contract OK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
