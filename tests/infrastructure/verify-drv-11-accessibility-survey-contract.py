"""Mac gate: DRV-11 accessibility surveys stay inference-DISABLED; UNKNOWN ≠ NO."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V42__site_accessibility_survey_foundation.sql": [
        "CREATE TABLE site_accessibility_surveys",
        "never infer wheelchair/parking/reach",
        "wheelchair_access VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN'",
        "CHECK (wheelchair_access IN ('UNKNOWN', 'VERIFIED_YES', 'VERIFIED_NO'))",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/accessibility/AccessibilityInferenceMode.java": [
        "enum AccessibilityInferenceMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/accessibility/AccessibilitySurveyService.java": [
        "class AccessibilitySurveyService",
        "AccessibilityInferenceMode.DISABLED",
        "INFERENCE_MODE",
        "AccessibilityAttributeValue.UNKNOWN",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/AccessibilitySurveyStatusView.java": [
        "boolean inferenceAllowed",
        "boolean unknownDistinctFromNo",
        "mode != AccessibilityInferenceMode.DISABLED",
        "true,\n                true",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/AccessibilitySurveyGraphQlController.java": [
        "accessibilitySurveyStatus",
        "recordAccessibilitySurvey",
        "Inference stays DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "accessibilitySurveyStatus(organizationId: ID!): AccessibilitySurveyStatus!",
        "inferenceMode: String!",
        "UNKNOWN must never be treated as VERIFIED_NO",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/AccessibilitySurveyGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "inferenceAllowed",
        "unknownDistinctFromNo",
        "isEqualTo(false)",
        "isEqualTo(true)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/accessibility/AccessibilitySurveyServiceTests.java": [
        "class AccessibilitySurveyServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/AccessibilitySurveyMigrationTests.java": [
        "class AccessibilitySurveyMigrationTests",
    ],
    "apps/driver-web/src/lib/accessibility-discovery-policy.ts": [
        'AccessibilityInferenceMode = "DISABLED"',
        'ACCESSIBILITY_INFERENCE_MODE: AccessibilityInferenceMode = "DISABLED"',
        "mayInferAccessibilityFromPhoto",
        "treatUnknownAsInaccessible",
        "return false;",
    ],
    "apps/driver-web/tests/accessibility-discovery-policy.test.mjs": [
        "accessibility-discovery-policy",
    ],
    "docs/audit/verification/drv-11/01-accessibility-discovery-foundation.md": [
        "AccessibilityInferenceMode.DISABLED",
        "V42__site_accessibility_survey_foundation.sql",
    ],
    "docs/audit/verification/drv-11/03-accessibility-survey-graphql-surface.md": [
        "accessibilitySurveyStatus",
        "inference DISABLED",
    ],
    "docs/audit/verification/drv-11/04-accessibility-survey-tip-regression.md": [
        "Tip SHA",
        "AccessibilityInferenceMode.DISABLED",
        "UNKNOWN` stays distinct",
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
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/AccessibilitySurveyGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("accessibilitySurveyStatus.inferenceMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("accessibilitySurveyStatus.inferenceAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("accessibilitySurveyStatus.unknownDistinctFromNo").entity(Boolean.class).isEqualTo(true)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/AccessibilitySurveyStatusView.java"
    ).read_text(encoding="utf-8")
    if "true,\n                true\n        )" not in status:
        errors.append("AccessibilitySurveyStatusView must keep unknownDistinctFromNo true")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"DRV-11 accessibility survey contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("DRV-11 accessibility survey tip contract OK (inference DISABLED; UNKNOWN ≠ NO).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
