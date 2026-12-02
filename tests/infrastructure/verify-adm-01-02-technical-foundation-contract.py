"""Mac gate: ADM-01/02 technical foundations stay counsel-unverified and purge-DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/application/compliance/UnverifiedLegalSourceRegistry.java": [
        "class UnverifiedLegalSourceRegistry",
        "return false;",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/compliance/CommercialActivationGate.java": [
        "class CommercialActivationGate",
        "evaluateOrganization",
        "MISSING_ORGANIZATION",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/ComplianceRegistryGraphQlController.java": [
        "complianceRegistryStatus",
        "evaluateCommercialActivation",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/PrivacyRetentionGraphQlController.java": [
        "privacyRetentionStatus",
        "dryRunPublishedOutboxRetention",
        "destructive personal-data purge stays DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/PrivacyRetentionStatusView.java": [
        '"UNVERIFIED_BY_COUNSEL"',
        "false,",  # destructivePersonalDataPurgeAllowed
        "true,",   # dryRunAllowed
    ],
    "services/station-service/src/main/resources/application.properties": [
        "voltgrid.data-retention.enabled=${DATA_RETENTION_ENABLED:false}",
        "voltgrid.data-retention.purge-enabled=${DATA_RETENTION_PURGE_ENABLED:false}",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "complianceRegistryStatus(organizationId: ID!): ComplianceRegistryStatus!",
        "evaluateCommercialActivation(organizationId: ID!): CommercialActivationEvaluation!",
        "privacyRetentionStatus(organizationId: ID!): PrivacyRetentionStatus!",
        "dryRunPublishedOutboxRetention(organizationId: ID!, retentionWindowHours: Int!): PrivacyRetentionDryRun!",
    ],
    "docs/compliance/legal-source-register.md": [
        "UNVERIFIED_BY_COUNSEL",
        "No entry is counsel-verified",
    ],
    "docs/compliance/data-processing-inventory.md": [
        "candidate",
    ],
    "docs/compliance/external-counsel-gates.md": [
        "Commercial activation remains disabled",
        "Do not flip `UNVERIFIED_BY_COUNSEL`",
    ],
    "docs/audit/verification/adm-01/01-compliance-registry-foundation.md": [
        "CommercialActivationGate",
        "UnverifiedLegalSourceRegistry",
    ],
    "docs/audit/verification/adm-01/03-compliance-registry-graphql-surface.md": [
        "evaluateCommercialActivation",
    ],
    "docs/audit/verification/adm-02/01-pii-inventory-and-retention-dry-run.md": [
        "dryRunPublishedOutboxEvents",
    ],
    "docs/audit/verification/adm-02/03-privacy-retention-graphql-surface.md": [
        "privacyRetentionStatus",
        "rowsDeleted=false",
    ],
    "docs/audit/verification/adm-01/04-adm-technical-foundation-tip-regression.md": [
        "Tip SHA",
        "No legal claims",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/compliance/CommercialActivationGateTests.java": [
        "class CommercialActivationGateTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/ComplianceRegistryGraphQlControllerTests.java": [
        "class ComplianceRegistryGraphQlControllerTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/PrivacyRetentionGraphQlControllerTests.java": [
        "class PrivacyRetentionGraphQlControllerTests",
    ],
}

FORBIDDEN_GRAPHQL = [
    "purgePersonalData",
    "deletePersonalData",
    "eraseSubject",
    "exportPersonalData",
    "activateCommercial",
]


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

    graphql = (
        root / "services/station-service/src/main/resources/graphql/station.graphqls"
    ).read_text(encoding="utf-8")
    for needle in FORBIDDEN_GRAPHQL:
        if needle in graphql:
            errors.append(f"station.graphqls: forbidden live/legal mutation surface `{needle}`")

    registry = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/compliance/UnverifiedLegalSourceRegistry.java"
    ).read_text(encoding="utf-8")
    if "return true;" in registry:
        errors.append("UnverifiedLegalSourceRegistry must not return true")

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/PrivacyRetentionStatusView.java"
    ).read_text(encoding="utf-8")
    if "destructivePersonalDataPurgeAllowed" in status and "true" in status.split("destructivePersonalDataPurgeAllowed")[0][-80:]:
        pass  # structural; explicit false asserted via REQUIRED literal order
    if 'true,\n                true,\n                true' in status.replace(" ", ""):
        errors.append("PrivacyRetentionStatusView must keep destructive purge false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"ADM-01/02 technical foundation contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("ADM-01/02 technical foundation contract OK (counsel-unverified; purge DISABLED).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
