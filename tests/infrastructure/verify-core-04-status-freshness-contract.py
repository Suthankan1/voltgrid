"""Mac gate: CORE-04 freshness trust stays fail-closed; STALE never available."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/domain/freshness/StatusFreshness.java": [
        "enum StatusFreshness",
        "FRESH",
        "STALE",
        "UNKNOWN",
        "STALE and UNKNOWN must never be treated as definitive availability",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/freshness/ConnectorStatusFreshnessEvaluator.java": [
        "class ConnectorStatusFreshnessEvaluator",
        "voltgrid.station.stale-after-seconds",
        "voltgrid.station.connector-status-max-future-skew-seconds",
        "StatusFreshness.UNKNOWN",
        "StatusFreshness.STALE",
        "StatusFreshness.FRESH",
        "status == ConnectorStatus.AVAILABLE && freshness == StatusFreshness.FRESH",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/ConnectorStatusFreshnessPolicyView.java": [
        "boolean commercialActivationWired",
        "boolean staleCountsAsAvailable",
        "false,\n                false",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/ConnectorStatusFreshnessGraphQlController.java": [
        "connectorStatusFreshnessPolicy",
        "ConnectorStatusFreshnessPolicyView.from",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationConnectorView.java": [
        "StatusFreshness statusFreshness",
        "boolean definitivelyAvailable",
        "freshnessEvaluator.evaluate",
        "freshnessEvaluator.isDefinitivelyAvailable",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "connectorStatusFreshnessPolicy(organizationId: ID!): ConnectorStatusFreshnessPolicy!",
        "staleCountsAsAvailable: Boolean!",
        "statusFreshness: StatusFreshness!",
        "definitivelyAvailable: Boolean!",
        "STALE/UNKNOWN must never be treated as free capacity",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/freshness/ConnectorStatusFreshnessEvaluatorTests.java": [
        "class ConnectorStatusFreshnessEvaluatorTests",
        "staleAvailableIsNeverDefinitivelyAvailable",
        "missingObservedAtIsUnknown",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/ConnectorStatusFreshnessGraphQlControllerTests.java": [
        "shouldReportFailClosedFreshnessPolicy",
        "commercialActivationWired",
        "staleCountsAsAvailable",
        "isEqualTo(false)",
    ],
    "docs/audit/verification/core-04/01-status-freshness-foundation.md": [
        "ConnectorStatusFreshnessEvaluator",
        "definitivelyAvailable",
    ],
    "docs/audit/verification/core-04/02-status-freshness-graphql-policy.md": [
        "connectorStatusFreshnessPolicy",
        "staleCountsAsAvailable",
        "commercialActivationWired",
    ],
    "apps/operator-web/src/lib/status-freshness-policy.ts": [
        "staleCountsAsAvailable",
        "commercialActivationWired",
        "interpretStatusFreshnessPolicy",
        "isHonestlyDefinitivelyAvailable",
        "staleCountsAsAvailable: false",
    ],
    "apps/operator-web/src/lib/status-freshness-api.ts": [
        "getConnectorStatusFreshnessPolicy",
        "connectorStatusFreshnessPolicy",
    ],
    "apps/operator-web/src/lib/station-detail-model.ts": [
        "freshnessPolicy",
        "definitivelyAvailableHonest",
        "isHonestlyDefinitivelyAvailable",
    ],
    "apps/operator-web/src/components/stations/connector-card.tsx": [
        "Freshness:",
        "definitivelyAvailableHonest",
    ],
    "apps/operator-web/src/components/stations/station-connectors-section.tsx": [
        "Status freshness",
        "staleCountsAsAvailable",
    ],
    "apps/operator-web/src/app/(operator)/stations/[stationId]/page.tsx": [
        "getConnectorStatusFreshnessPolicy",
        "freshnessPolicy",
    ],
    "apps/operator-web/tests/status-freshness-policy.test.mjs": [
        "freshness policy interpretation refuses stale-as-available echoes",
        "honest definitive availability requires AVAILABLE and FRESH",
    ],
    "docs/audit/verification/core-04/05-operator-status-freshness-ui.md": [
        "connectorStatusFreshnessPolicy",
        "STALE/UNKNOWN never count as free capacity",
    ],
    "docs/audit/verification/core-04/03-status-freshness-tip-regression.md": [
        "Tip SHA",
        "staleCountsAsAvailable",
        "commercialActivationWired",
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

    policy_view = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/ConnectorStatusFreshnessPolicyView.java"
    ).read_text(encoding="utf-8")
    # from() hard-codes both gates false
    if "false,\n                false\n        )" not in policy_view and "false,\n                false\n)" not in policy_view:
        # tolerate indentation variants already covered by REQUIRED snippet; keep explicit check
        if policy_view.count("false") < 2:
            errors.append("ConnectorStatusFreshnessPolicyView must keep both gates false")

    graphql_test = (
        root
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/ConnectorStatusFreshnessGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    if (
        '.path("connectorStatusFreshnessPolicy.commercialActivationWired").entity(Boolean.class).isEqualTo(false)'
        not in graphql_test
        or '.path("connectorStatusFreshnessPolicy.staleCountsAsAvailable").entity(Boolean.class).isEqualTo(false)'
        not in graphql_test
    ):
        errors.append("GraphQL test must assert both freshness policy gates DISABLED")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"CORE-04 status freshness contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("CORE-04 status freshness tip contract OK (STALE never available; gates DISABLED).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
