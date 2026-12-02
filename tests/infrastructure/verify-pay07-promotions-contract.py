"""Mac gate: PAY-07 promotions stay PromotionApplicationMode.DISABLED (no live payments).

Static checks only — no live discount apply, historic bill mutation, or commercial enablement.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V52__promotion_foundation.sql": [
        "promotion",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/infrastructure/persistence/jpa/JpaPromotionStore.java": [
        "class JpaPromotionStore",
        "PromotionApplicationMode.DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/promotion/PromotionService.java": [
        "APPLICATION_MODE = PromotionApplicationMode.DISABLED",
        "live application DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/promotion/PromotionApplicationMode.java": [
        "enum PromotionApplicationMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/PromotionGraphQlController.java": [
        "Live application stays DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "promotionStatus(organizationId: ID!): PromotionStatus!",
        "promotionRules(organizationId: ID!): [PromotionRule!]!",
        "publishSandboxPromotion(input: PublishSandboxPromotionInput!): PromotionRule!",
    ],
    "apps/operator-web/src/lib/promotion-policy.ts": [
        'PromotionApplicationMode = "DISABLED"',
        "PROMOTION_APPLICATION_MODE",
        "mayApplyLivePromotion",
        "mayMutateHistoricBills",
        "interpretPromotionStatus",
    ],
    "apps/operator-web/src/lib/promotion-api.ts": [
        "getPromotionSnapshot",
        "promotionStatus",
        "promotionRules",
    ],
    "apps/operator-web/src/lib/promotion-model.ts": [
        "buildPromotionModel",
    ],
    "apps/operator-web/src/app/(operator)/promotions/page.tsx": [
        "getPromotionSnapshot",
        "PromotionView",
    ],
    "apps/operator-web/src/components/payments/promotion-view.tsx": [
        "PromotionView",
        "PromotionApplicationMode stays DISABLED",
    ],
    "apps/operator-web/tests/promotion-policy.test.mjs": [
        "PROMOTION_APPLICATION_MODE",
        "DISABLED",
        "mayApplyLivePromotion",
        "gate interpretation refuses enabled live-apply echoes",
    ],
    "apps/operator-web/tests/promotion-model.test.mjs": [
        "live rules ignore authorized application echoes",
    ],
    "apps/operator-web/tests/promotion-components.test.mjs": [
        "PromotionView renders live rules with application disabled banner",
    ],
    "docs/audit/verification/pay-07/05-operator-promotions-ui.md": [
        "promotionStatus",
        "promotionRules",
        "DISABLED",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/promotion/PromotionServiceTests.java": [
        "class PromotionServiceTests",
        "PromotionApplicationMode.DISABLED",
    ],
    "docs/audit/verification/pay-07/01-promotion-foundation.md": [
        "PromotionApplicationMode.DISABLED",
    ],
    "docs/audit/verification/pay-07/02-jpa-promotion-store.md": [
        "JpaPromotionStore",
        "DISABLED",
    ],
    "docs/audit/verification/pay-07/03-promotion-graphql-surface.md": [
        "promotionStatus",
        "DISABLED",
    ],
    "docs/audit/verification/pay-07/04-promotions-tip-regression.md": [
        "Tip SHA",
        "DISABLED",
        "No live payments",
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

    readme = root / "docs/audit/verification/pay-07/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        for link in (
            "01-promotion-foundation.md",
            "02-jpa-promotion-store.md",
            "03-promotion-graphql-surface.md",
            "04-promotions-tip-regression.md",
            "05-operator-promotions-ui.md",
        ):
            if link not in text:
                errors.append(f"pay-07/README.md: missing link to {link}")
    else:
        errors.append("missing pay-07/README.md")

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/promotion/PromotionService.java"
    )
    if service.is_file():
        text = service.read_text(encoding="utf-8")
        if "APPLICATION_MODE = PromotionApplicationMode.ENABLED" in text:
            errors.append("PromotionService: live application must stay DISABLED")

    policy = root / "apps/operator-web/src/lib/promotion-policy.ts"
    if policy.is_file():
        text = policy.read_text(encoding="utf-8")
        if 'PROMOTION_APPLICATION_MODE: PromotionApplicationMode = "ENABLED"' in text:
            errors.append("promotion-policy must keep PROMOTION_APPLICATION_MODE DISABLED")
        if "mayMutateHistoricBills" in text and "return true" in text.split("mayMutateHistoricBills")[1][:80]:
            errors.append("mayMutateHistoricBills must stay false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"PAY-07 promotions contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("PAY-07 V52 + JpaPromotionStore + GraphQL promotion anchors present.")
    print("PromotionApplicationMode stays DISABLED; no live payments / historic bill mutation.")
    print("Still not claimed: live discounts, CommercialActivation, #51 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
