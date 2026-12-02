"""Mac gate: OPS-04 SLA analytics stays public-uptime-claim DISABLED.

Static checks only — no Trust Layer public uptime, firmware OTA, or commercial enablement.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/operations-service/src/main/resources/db/migration/V11__sla_reliability_analytics_foundation.sql": [
        "CREATE TABLE sla_observation_windows",
        "sla_metric_snapshots",
        "organization_id",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/infrastructure/persistence/sla/JpaSlaAnalyticsStore.java": [
        "class JpaSlaAnalyticsStore",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/application/sla/SlaAnalyticsService.java": [
        "PUBLIC_UPTIME_CLAIM_MODE = PublicUptimeClaimMode.DISABLED",
        "boolean insufficient = denominator == 0",
    ],
    "services/operations-service/src/main/java/com/voltgrid/operations/api/graphql/SlaAnalyticsGraphQlController.java": [
        "public SlaAnalyticsStatusView slaAnalyticsStatus(",
        "public SlaObservationWindowView slaObservationWindow(",
        "public List<SlaMetricSnapshotView> slaMetrics(",
        "public SlaObservationWindowView openSlaObservationWindow(",
        "public SlaMetricSnapshotView computeSlaRatioMetric(",
        "public SlaMetricSnapshotView computeSlaMttr(",
        "authorizedOrganization(",
        "PublicUptimeClaimMode stays DISABLED",
    ],
    "services/operations-service/src/main/resources/graphql/schema.graphqls": [
        "slaAnalyticsStatus(organizationId: String): SlaAnalyticsStatus!",
        "slaObservationWindow(windowId: ID!, organizationId: String): SlaObservationWindow",
        "slaMetrics(organizationId: String): [SlaMetricSnapshot!]!",
        "openSlaObservationWindow(input: OpenSlaObservationWindowInput!): SlaObservationWindow!",
        "computeSlaRatioMetric(input: ComputeSlaRatioMetricInput!): SlaMetricSnapshot!",
        "computeSlaMttr(input: ComputeSlaMttrInput!): SlaMetricSnapshot!",
    ],
    "apps/operator-web/src/lib/sla-analytics-policy.ts": [
        'PublicUptimeClaimMode = "DISABLED"',
        "PUBLIC_UPTIME_CLAIM_MODE",
        "mayPublishPublicUptimeClaim",
    ],
    "apps/operator-web/tests/sla-analytics-policy.test.mjs": [
        "PUBLIC_UPTIME_CLAIM_MODE",
        "DISABLED",
        "mayPublishPublicUptimeClaim",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/application/sla/SlaAnalyticsServiceTests.java": [
        "class SlaAnalyticsServiceTests",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/application/sla/JpaSlaAnalyticsStoreIntegrationTests.java": [
        "class JpaSlaAnalyticsStoreIntegrationTests",
    ],
    "services/operations-service/src/test/java/com/voltgrid/operations/api/graphql/SlaAnalyticsGraphQlControllerTests.java": [
        "class SlaAnalyticsGraphQlControllerTests",
    ],
    "docs/audit/verification/ops-04/01-sla-analytics-foundation.md": [
        "PublicUptimeClaimMode.DISABLED",
    ],
    "docs/audit/verification/ops-04/02-jpa-sla-analytics-store.md": [
        "JpaSlaAnalyticsStore",
    ],
    "docs/audit/verification/ops-04/03-sla-analytics-graphql-surface.md": [
        "slaAnalyticsStatus",
        "DISABLED",
    ],
    "docs/audit/verification/ops-04/04-sla-analytics-tip-regression.md": [
        "Tip SHA",
        "07751620",
        "DISABLED",
        "public uptime",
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

    readme = root / "docs/audit/verification/ops-04/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        for link in (
            "01-sla-analytics-foundation.md",
            "02-jpa-sla-analytics-store.md",
            "03-sla-analytics-graphql-surface.md",
            "04-sla-analytics-tip-regression.md",
        ):
            if link not in text:
                errors.append(f"ops-04/README.md: missing link to {link}")
    else:
        errors.append("missing ops-04/README.md")

    service = (
        root
        / "services/operations-service/src/main/java/com/voltgrid/operations/application/sla/SlaAnalyticsService.java"
    )
    if service.is_file():
        text = service.read_text(encoding="utf-8")
        if "PUBLIC_UPTIME_CLAIM_MODE = PublicUptimeClaimMode.ENABLED" in text:
            errors.append("SlaAnalyticsService: public uptime claim must stay DISABLED")

    policy = root / "apps/operator-web/src/lib/sla-analytics-policy.ts"
    if policy.is_file():
        text = policy.read_text(encoding="utf-8")
        claim = text.find("mayPublishPublicUptimeClaim")
        # while DISABLED the early return false must remain
        if claim >= 0 and 'PUBLIC_UPTIME_CLAIM_MODE === "DISABLED"' not in text:
            errors.append("sla-analytics-policy must short-circuit when PUBLIC_UPTIME_CLAIM_MODE is DISABLED")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"OPS-04 SLA analytics contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("OPS-04 V11 + JpaSlaAnalyticsStore + GraphQL SLA anchors present.")
    print("PublicUptimeClaimMode stays DISABLED; zero denom never becomes 100%.")
    print("Still not claimed: dashboard UI, Trust Layer uptime, firmware OTA, #53 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
