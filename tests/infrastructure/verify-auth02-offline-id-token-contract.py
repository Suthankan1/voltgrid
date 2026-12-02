"""Mac gate: AUTH-02 offline idToken / local-list stays OfflineLocalListMode.DISABLED.

Static checks only — no SendLocalList live path, hardware RFID offline, or commercial enablement.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/domain/auth/OfflineLocalListMode.java": [
        "enum OfflineLocalListMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/auth/OfflineIdTokenLocalListPolicyService.java": [
        "OFFLINE_LOCAL_LIST_MODE = OfflineLocalListMode.DISABLED",
        "maySyncLocalListToCharger",
        "mayAuthorizeIdTokenFromLocalListOffline",
        "sendLocalListEnabled",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/OfflineIdTokenLocalListGraphQlController.java": [
        "offlineIdTokenLocalListStatus",
        "ORG_READ",
        "OfflineLocalListMode stays DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/OfflineIdTokenLocalListStatusView.java": [
        "commercialActivationWired",
        "false",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "offlineIdTokenLocalListStatus(organizationId: ID!): OfflineIdTokenLocalListStatus!",
        "type OfflineIdTokenLocalListStatus",
        "sendLocalListEnabled: Boolean!",
    ],
    "apps/operator-web/src/lib/offline-id-token-policy.ts": [
        'DISABLED: "DISABLED"',
        "OFFLINE_LOCAL_LIST_MODE",
        "maySyncLocalListToCharger",
        "sendLocalListEnabled",
    ],
    "apps/operator-web/tests/offline-id-token-policy.test.mjs": [
        "OFFLINE_LOCAL_LIST_MODE",
        "DISABLED",
        "sendLocalListEnabled",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/auth/OfflineIdTokenLocalListPolicyServiceTests.java": [
        "class OfflineIdTokenLocalListPolicyServiceTests",
        "OfflineLocalListMode.DISABLED",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/OfflineIdTokenLocalListGraphQlControllerTests.java": [
        "class OfflineIdTokenLocalListGraphQlControllerTests",
        "offlineIdTokenLocalListStatus",
        "DISABLED",
    ],
    "docs/audit/verification/auth-02/01-offline-id-token-local-list-foundation.md": [
        "OfflineLocalListMode.DISABLED",
        "SendLocalList",
    ],
    "docs/audit/verification/auth-02/02-offline-id-token-graphql-surface.md": [
        "offlineIdTokenLocalListStatus",
        "DISABLED",
    ],
    "docs/audit/verification/auth-02/03-offline-id-token-tip-regression.md": [
        "Tip SHA",
        "07751620",
        "DISABLED",
        "SendLocalList",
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

    readme = root / "docs/audit/verification/auth-02/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        for link in (
            "01-offline-id-token-local-list-foundation.md",
            "02-offline-id-token-graphql-surface.md",
            "03-offline-id-token-tip-regression.md",
        ):
            if link not in text:
                errors.append(f"auth-02/README.md: missing link to {link}")
    else:
        errors.append("missing auth-02/README.md")

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/auth/OfflineIdTokenLocalListPolicyService.java"
    )
    if service.is_file():
        text = service.read_text(encoding="utf-8")
        if "OFFLINE_LOCAL_LIST_MODE = OfflineLocalListMode.ENABLED" in text:
            errors.append("OfflineIdTokenLocalListPolicyService: local-list mode must stay DISABLED")
        if "return true;" in text and "maySyncLocalListToCharger" in text:
            # soft check — body must short-circuit on DISABLED
            if "OFFLINE_LOCAL_LIST_MODE != OfflineLocalListMode.DISABLED" not in text:
                errors.append("maySyncLocalListToCharger must key off DISABLED mode")

    # Fail closed: no SendLocalList handler claiming live enablement in station OCPP path
    ocpp_roots = [
        root / "services/station-service/src/main/java",
    ]
    for ocpp_root in ocpp_roots:
        if not ocpp_root.is_dir():
            continue
        for path in ocpp_root.rglob("*.java"):
            text = path.read_text(encoding="utf-8", errors="ignore")
            if "SendLocalList" in text and "ENABLED" in text and "OfflineLocalListMode" not in text:
                # ignore comments about future work; flag only suspicious live wiring
                if "SendLocalListEnabled = true" in text or "sendLocalListEnabled = true" in text:
                    errors.append(f"{path.relative_to(root)}: SendLocalList must not be live-enabled")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"AUTH-02 offline idToken contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("AUTH-02 OfflineLocalListMode.DISABLED + GraphQL/policy anchors present.")
    print("SendLocalList and offline idToken authorize stay off.")
    print("Still not claimed: hardware local-list, physical RFID offline, #22 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
