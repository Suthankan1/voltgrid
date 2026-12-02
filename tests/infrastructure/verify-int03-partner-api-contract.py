"""Mac gate: INT-03 partner API stays activation-DISABLED (fixtures/sandbox only).

Static checks only — no live partner traffic, webhook delivery, OCPI, or commercial enablement.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V50__partner_api_readiness_foundation.sql": [
        "CREATE TABLE partner_api_clients",
        "key_fingerprint_sha256",
        "live_traffic_authorized",
        "chk_pac_live_gate",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/infrastructure/persistence/jpa/JpaPartnerApiStore.java": [
        "class JpaPartnerApiStore",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/partner/PartnerApiReadinessService.java": [
        "ACTIVATION_MODE = PartnerApiActivationMode.DISABLED",
        "public PartnerApiClient registerSandboxClient(",
        "public PartnerWebhookSubscription registerSandboxWebhook(",
        "sha256Hex(rawApiKeyMaterial)",
        "Partner API/webhook activation is DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/PartnerApiGraphQlController.java": [
        "public PartnerApiStatusView partnerApiStatus(",
        "public List<PartnerWebhookSubscriptionView> partnerWebhookSubscriptions(",
        "public PartnerApiClientView registerSandboxPartnerApiClient(",
        "public PartnerWebhookSubscriptionView registerSandboxPartnerWebhook(",
        "Permission.ORG_READ",
        "Permission.ORG_MANAGE",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "partnerApiStatus(organizationId: ID!): PartnerApiStatus!",
        "partnerApiClients(organizationId: ID!): [PartnerApiClient!]!",
        "partnerApiClient(organizationId: ID!, clientId: ID!): PartnerApiClient",
        "partnerWebhookSubscriptions(organizationId: ID!): [PartnerWebhookSubscription!]!",
        "registerSandboxPartnerApiClient(input: RegisterSandboxPartnerApiClientInput!): PartnerApiClient!",
        "registerSandboxPartnerWebhook(input: RegisterSandboxPartnerWebhookInput!): PartnerWebhookSubscription!",
    ],
    "apps/operator-web/src/lib/partner-api-policy.ts": [
        'PartnerApiActivationMode = "DISABLED"',
        "PARTNER_API_ACTIVATION_MODE",
        "mayAuthorizeLivePartnerTraffic",
        "mayDeliverLiveWebhooks",
        "return false",
    ],
    "apps/operator-web/tests/partner-api-policy.test.mjs": [
        "PARTNER_API_ACTIVATION_MODE",
        "DISABLED",
        "mayAuthorizeLivePartnerTraffic",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/partner/PartnerApiReadinessServiceTests.java": [
        "class PartnerApiReadinessServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/partner/JpaPartnerApiStoreIntegrationTests.java": [
        "class JpaPartnerApiStoreIntegrationTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/PartnerApiGraphQlControllerTests.java": [
        "class PartnerApiGraphQlControllerTests",
    ],
    "docs/audit/verification/int-03/01-partner-api-readiness.md": [
        "PartnerApiActivationMode.DISABLED",
    ],
    "docs/audit/verification/int-03/02-jpa-partner-api-store.md": [
        "JpaPartnerApiStore",
    ],
    "docs/audit/verification/int-03/03-partner-api-graphql-surface.md": [
        "partnerApiStatus",
        "DISABLED",
    ],
    "docs/audit/verification/int-03/04-partner-api-tip-regression.md": [
        "Tip SHA",
        "22d55332",
        "DISABLED",
        "fixtures",
        "no partner claims",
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

    readme = root / "docs/audit/verification/int-03/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        for link in (
            "01-partner-api-readiness.md",
            "02-jpa-partner-api-store.md",
            "03-partner-api-graphql-surface.md",
            "04-partner-api-tip-regression.md",
        ):
            if link not in text:
                errors.append(f"int-03/README.md: missing link to {link}")
    else:
        errors.append("missing int-03/README.md")

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/partner/PartnerApiReadinessService.java"
    )
    if service.is_file():
        text = service.read_text(encoding="utf-8")
        if "ACTIVATION_MODE = PartnerApiActivationMode.ENABLED" in text:
            errors.append("PartnerApiReadinessService: activation must stay DISABLED")
        if "PartnerApiActivationMode.DISABLED" not in text:
            errors.append("PartnerApiReadinessService: DISABLED activation mode missing")

    policy = root / "apps/operator-web/src/lib/partner-api-policy.ts"
    if policy.is_file():
        text = policy.read_text(encoding="utf-8")
        live = text.find("mayAuthorizeLivePartnerTraffic")
        if live >= 0 and "return true" in text[live : live + 160]:
            errors.append("partner-api-policy.mayAuthorizeLivePartnerTraffic must remain false while DISABLED")
        deliver = text.find("mayDeliverLiveWebhooks")
        if deliver >= 0 and "return true" in text[deliver : deliver + 120]:
            errors.append("partner-api-policy.mayDeliverLiveWebhooks must remain false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"INT-03 partner API contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("INT-03 V50 + JpaPartnerApiStore + sandbox GraphQL anchors present.")
    print("Activation stays DISABLED; fixtures/sandbox only — no partner claims.")
    print("Still not claimed: live traffic, webhook delivery, OCPI, #44 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
