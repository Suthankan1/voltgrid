"""Mac gate: ADM-04 fraud/risk — AdverseAction DISABLED; no bulk audit export; redaction."""
from __future__ import annotations

import re
import sys
from pathlib import Path

REQUIRED = {
    "services/operations-service/src/main/resources/db/migration/V10__fraud_risk_review_foundation.sql": [
        "CREATE TABLE fraud_risk_rules",
        "CREATE TABLE fraud_risk_flags",
        "No automatic adverse decisions",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/domain/fraud/AdverseActionMode.java": [
        "DISABLED",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/fraud/FraudRiskService.java": [
        "ADVERSE_ACTION_MODE = AdverseActionMode.DISABLED",
        "automatic adverse actions must stay DISABLED",
        "redactEvidence",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/FraudRiskStatusView.java": [
        "FraudRiskService.ADVERSE_ACTION_MODE.name()",
        "false,\n                true",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/FraudRiskGraphQlController.java": [
        "AdverseActionMode stays DISABLED",
        "fraudRiskStatus",
        "fraudRiskQueue",
        "reviewFraudRiskFlag",
    ],
    "services/operations-service/src/main/resources/graphql/schema.graphqls": [
        "fraudRiskStatus(organizationId: String): FraudRiskStatus!",
        "adverseActionMode stays DISABLED — flags queue for manual review only",
        "Always false while AdverseActionMode is DISABLED",
        "adverseActionApplied: Boolean!",
    ],
    "apps/operator-web/src/lib/fraud-risk-policy.ts": [
        'export type AdverseActionMode = "DISABLED"',
        "mayApplyAutomaticAdverseAction",
        "redactEvidence",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/application/fraud/FraudRiskServiceTests.java": [
        "class FraudRiskServiceTests",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/api/graphql/FraudRiskGraphQlControllerTests.java": [
        "class FraudRiskGraphQlControllerTests",
    ],
    "apps/operator-web/tests/fraud-risk-policy.test.mjs": [
        "DISABLED",
    ],
    "docs/audit/verification/adm-04/01-fraud-risk-foundation.md": [
        "AdverseActionMode.DISABLED",
    ],
    "docs/audit/verification/adm-04/03-fraud-risk-graphql-surface.md": [
        "`AdverseActionMode` stays DISABLED",
        "adverseActionApplied` always false",
    ],
    "docs/audit/verification/adm-04/04-fraud-risk-tip-regression.md": [
        "Tip SHA",
        "no bulk audit export",
        "CommercialActivationGate",
    ],
}

EXPORT_MUTATION_RE = re.compile(
    r"export\w*Fraud|export\w*Audit|fraud\w*Export",
    re.I,
)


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

    schema = (
        root / "services/operations-service/src/main/resources/graphql/schema.graphqls"
    ).read_text(encoding="utf-8")
    if EXPORT_MUTATION_RE.search(schema):
        errors.append("operations GraphQL must not expose fraud/audit bulk export mutations")

    service = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/application/fraud/FraudRiskService.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in service:
        errors.append("FraudRiskService must not wire CommercialActivationGate")

    status = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/FraudRiskStatusView.java"
    ).read_text(encoding="utf-8")
    body = status.split("current()", 1)[-1]
    if "true,\n                false" in body or re.search(r"adverseActionAllowed,\s*\n\s*true", body):
        errors.append("FraudRiskStatusView.current must keep adverseActionAllowed false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"ADM-04 fraud/risk contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "ADM-04 fraud/risk tip contract OK "
        "(AdverseAction DISABLED; manual review; no bulk audit export)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
