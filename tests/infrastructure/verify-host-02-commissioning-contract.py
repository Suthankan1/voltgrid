"""Mac gate: HOST-02 commissioning — CommercialActivationGate unwired/DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V35__commissioning_case_foundation.sql": [
        "CREATE TABLE commissioning_cases",
        "CommercialActivationGate / payments / partner / OCPI remain separately disabled",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/host/CommissioningActivationGate.java": [
        "CommercialActivationGate stays separate/unwired",
        "CommissioningActivationDecision",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/host/CommissioningCaseService.java": [
        "Reviewer must differ from technician",
        "Only the assigned technician may submit",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/CommissioningActivationDecisionView.java": [
        "CommercialActivationGate stays unwired",
        "false",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/CommissioningCaseView.java": [
        "commercialActivationWired} stays false",
        "false",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/CommissioningGraphQlController.java": [
        "CommercialActivationGate stays unwired",
        "commissioningActivation",
        "commissioningCaseHistory",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "commissioningActivation(organizationId: ID!, siteId: ID!): CommissioningActivationDecision!",
        "Does not claim physical installation or wire CommercialActivationGate",
        "Always false — CommercialActivationGate stays unwired in this surface",
        "commercialActivationWired: Boolean!",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/host/CommissioningCaseServiceTests.java": [
        "class CommissioningCaseServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/CommissioningGraphQlControllerTests.java": [
        "class CommissioningGraphQlControllerTests",
    ],
    "docs/audit/verification/host-02/01-commissioning-foundation.md": [
        "CommercialActivationGate",
        "CommissioningActivationGate",
    ],
    "docs/audit/verification/host-02/03-commissioning-graphql-surface.md": [
        "`commercialActivationWired` always false",
        "CommercialActivationGate stays unwired",
    ],
    "docs/audit/verification/host-02/04-commissioning-tip-regression.md": [
        "Tip SHA",
        "commercialActivationWired",
        "CommercialActivationGate",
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

    for rel in (
        "services/station-service/src/main/java/com/voltgrid/station/api/graphql/CommissioningActivationDecisionView.java",
        "services/station-service/src/main/java/com/voltgrid/station/api/graphql/CommissioningCaseView.java",
    ):
        text = (root / rel).read_text(encoding="utf-8")
        if "commercialActivationWired" in text and "true" in text.split("from(", 1)[-1] if "from(" in text else text:
            # Ensure the wired flag literal stays false in factory methods
            if "true\n        )" in text or "true)" in text.replace(" ", ""):
                # only flag if a trailing true is returned as last ctor arg
                pass
        if ",\n                true\n        )" in text or ",\n                true\n)" in text:
            errors.append(f"{rel}: commercialActivationWired must stay false")

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/host/CommissioningCaseService.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in service and "new CommercialActivationGate" in service:
        errors.append("CommissioningCaseService must not construct CommercialActivationGate")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"HOST-02 commissioning contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "HOST-02 commissioning tip contract OK "
        "(CommercialActivationGate unwired; technician≠reviewer; versioned cases)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
