"""Mac gate: VG-202/SEC-04 denied-action audit stays wired on production paths."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/application/security/AdministrativeAuditService.java": [
        "@Transactional(propagation = Propagation.REQUIRES_NEW)",
        "public AdministrativeAuditEventEntity recordDeniedEvent(",
        '"DENIED"',
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationGraphQlExceptionHandler.java": [
        "handleAccessDenied",
        "TenantAccessDeniedException",
        "audits.recordDeniedEvent(",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/security/OrganizationAccessController.java": [
        "recordDeniedEvent(",
        "ORGANIZATION_ACCESS_DENIED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/security/DeniedAuditController.java": [
        '@RequestMapping("/api/operator/denied-audit")',
        "audit.recordDeniedEvent(",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/security/DeniedAuditClient.java": [
        'uri("/api/operator/denied-audit")',
        '"OPERATIONS_TENANT_ACCESS_DENIED"',
        "recordTenantDenial",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/StationStatusGraphQlController.java": [
        "DeniedAuditClient",
        "deniedAuditClient",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/DeniedAdministrativeAuditIntegrationTests.java": [
        "class DeniedAdministrativeAuditIntegrationTests",
        "deniedAuditSurvivesOuterTransactionRollback",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/security/OrganizationAccessDeniedAuditTests.java": [
        "class OrganizationAccessDeniedAuditTests",
        "recordDeniedEvent",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/security/DeniedAuditControllerTests.java": [
        "class DeniedAuditControllerTests",
    ],
    "docs/audit/verification/vg-202/final-acceptance/07-denied-action-audit-production-paths.md": [
        "recordDeniedEvent",
        "StationGraphQlExceptionHandler",
    ],
    "docs/audit/verification/vg-202/final-acceptance/13-operations-denied-audit-inventory.md": [
        "OPERATIONS_TENANT_ACCESS_DENIED",
        "DeniedAuditClient",
    ],
    "docs/audit/verification/vg-202/final-acceptance/16-denied-action-audit-tip-regression.md": [
        "Tip SHA",
        "REQUIRES_NEW",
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

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"VG-202 denied-audit contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("VG-202/SEC-04 denied-action audit production-path contract OK.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
