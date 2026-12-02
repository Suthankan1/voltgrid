"""Mac gate: OPS-05 offline resilience stays fail-closed; no fabricated settlement."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/domain/resilience/ChargerOfflineCapabilityMode.java": [
        "enum ChargerOfflineCapabilityMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/command/LiveHardwareDispatchMode.java": [
        "enum LiveHardwareDispatchMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/resilience/OfflineResiliencePolicyService.java": [
        "class OfflineResiliencePolicyService",
        "ChargerOfflineCapabilityMode.DISABLED",
        "LiveHardwareDispatchMode.DISABLED",
        "mayOfferUniversalOfflineStart()",
        "return false;",
        "mayDispatchRemoteCommandWhileStationOffline()",
        "QUEUE_RECONCILIATION_CANDIDATE",
        "no fabricated settlement",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/resilience/NoOpOfflineResilienceReconciliationPort.java": [
        "class NoOpOfflineResilienceReconciliationPort",
        "free of invented settlement",
        "openIncompleteSessionCandidate",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/OfflineResilienceStatusView.java": [
        "universalOfflineStartAllowed",
        "remoteCommandWhileOfflineAllowed",
        "localOfflineAuthorizationAllowed",
        "policy.mayOfferUniversalOfflineStart()",
        "policy.mayDispatchRemoteCommandWhileStationOffline()",
        "policy.mayAuthorizeLocallyOffline()",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/OfflineResilienceGraphQlController.java": [
        "offlineResilienceStatus",
        "offlineDisconnectDisposition",
        "LiveHardwareDispatchMode stay DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "offlineResilienceStatus(organizationId: ID!): OfflineResilienceStatus!",
        "universalOfflineStartAllowed: Boolean!",
        "remoteCommandWhileOfflineAllowed: Boolean!",
        "Always false while ChargerOfflineCapabilityMode is DISABLED",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/OfflineResilienceGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "universalOfflineStartAllowed",
        "remoteCommandWhileOfflineAllowed",
        "localOfflineAuthorizationAllowed",
        "isEqualTo(false)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/resilience/OfflineResiliencePolicyServiceTests.java": [
        "class OfflineResiliencePolicyServiceTests",
    ],
    "apps/driver-web/src/lib/driver-feature-gates.ts": [
        "universalOfflineStart: false",
        "chargerOfflineAuthorization: false",
        "offlineSensitiveFinancialCache: false",
    ],
    "apps/driver-web/src/lib/connectivity-resilience-policy.ts": [
        'DISABLED: "DISABLED"',
        "mayAttemptOfflineStart",
        "currentChargerOfflineCapabilityMode",
    ],
    "apps/driver-web/tests/connectivity-resilience-policy.test.mjs": [
        "connectivity-resilience-policy",
    ],
    "docs/audit/verification/ops-05/01-offline-resilience-foundation.md": [
        "OfflineResiliencePolicyService",
        "ChargerOfflineCapabilityMode.DISABLED",
    ],
    "docs/audit/verification/ops-05/02-offline-resilience-graphql-surface.md": [
        "offlineResilienceStatus",
        "LiveHardwareDispatchMode",
    ],
    "docs/audit/verification/ops-05/03-offline-resilience-tip-regression.md": [
        "Tip SHA",
        "ChargerOfflineCapabilityMode",
        "LiveHardwareDispatchMode",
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

    policy = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/resilience/OfflineResiliencePolicyService.java"
    ).read_text(encoding="utf-8")
    if "ChargerOfflineCapabilityMode.DISABLED" not in policy or "LiveHardwareDispatchMode.DISABLED" not in policy:
        errors.append("OfflineResiliencePolicyService must keep both capability modes DISABLED")
    if "return false;" not in policy:
        errors.append("mayOfferUniversalOfflineStart must remain false")

    gql_test = (
        root
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/OfflineResilienceGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for path_assert in (
        '.path("offlineResilienceStatus.chargerOfflineCapabilityMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("offlineResilienceStatus.liveHardwareDispatchMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("offlineResilienceStatus.universalOfflineStartAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("offlineResilienceStatus.remoteCommandWhileOfflineAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("offlineResilienceStatus.localOfflineAuthorizationAllowed").entity(Boolean.class).isEqualTo(false)',
    ):
        if path_assert not in gql_test:
            errors.append(f"GraphQL test missing fail-closed assert: {path_assert}")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"OPS-05 offline resilience contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("OPS-05 offline resilience tip contract OK (gates DISABLED; no fabricated settlement).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
