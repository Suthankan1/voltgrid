"""Mac gate: DRV-10 en/si/ta localization stays architecture-only on tip.

Static checks only — does not claim native-speaker review or enable commercial gates.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "apps/operator-web/src/i18n/locales.ts": [
        '["en", "si", "ta"]',
        'DEFAULT_LOCALE: AppLocale = "en"',
    ],
    "apps/operator-web/src/i18n/catalog.ts": [
        'TRANSLATION_REVIEW_STATUS = "UNVERIFIED_BY_NATIVE_REVIEW"',
        "missingKeys",
        "assertCatalogComplete",
        "enMessages",
        "siMessages",
        "taMessages",
    ],
    "apps/operator-web/src/i18n/format.ts": [
        "formatLkr",
        "Asia/Colombo",
        "si-LK",
        "ta-LK",
    ],
    "apps/operator-web/src/i18n/messages/en.ts": [],
    "apps/operator-web/src/i18n/messages/si.ts": [],
    "apps/operator-web/src/i18n/messages/ta.ts": [],
    "apps/operator-web/tests/i18n-foundation.test.mjs": [
        "i18n",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/localization/LocalizationCatalogService.java": [
        'TRANSLATION_REVIEW_STATUS = "UNVERIFIED_BY_NATIVE_REVIEW"',
        "nativeReviewClaimed()",
        "return false",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/LocalizationGraphQlController.java": [
        "localizationStatus",
        "localizationCatalog",
        "resolveLocalizationLocale",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "localizationStatus(organizationId: ID!): LocalizationStatus!",
        "localizationCatalog(organizationId: ID!, locale: String!): [LocalizationMessage!]!",
        "resolveLocalizationLocale(organizationId: ID!, preferredLocale: String): String!",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/LocalizationGraphQlControllerTests.java": [
        "class LocalizationGraphQlControllerTests",
    ],
    "docs/audit/verification/drv-10/01-localization-architecture-foundation.md": [
        "UNVERIFIED_BY_NATIVE_REVIEW",
    ],
    "docs/audit/verification/drv-10/03-localization-graphql-surface.md": [
        "localizationStatus",
    ],
    "docs/audit/verification/drv-10/04-localization-tip-regression.md": [
        "Tip SHA",
        "22d55332",
        "UNVERIFIED_BY_NATIVE_REVIEW",
        "DISABLED",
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

    readme = root / "docs/audit/verification/drv-10/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        if "03-localization-graphql-surface.md" not in text:
            errors.append("drv-10/README.md: missing link to 03-localization-graphql-surface.md")
        if "04-localization-tip-regression.md" not in text:
            errors.append("drv-10/README.md: missing link to 04-localization-tip-regression.md")
    else:
        errors.append("missing drv-10/README.md")

    svc = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/localization/LocalizationCatalogService.java"
    )
    if svc.is_file():
        text = svc.read_text(encoding="utf-8")
        claimed = text.find("nativeReviewClaimed()")
        if claimed >= 0 and "return true" in text[claimed : claimed + 120]:
            errors.append("LocalizationCatalogService.nativeReviewClaimed must remain false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"DRV-10 localization contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("DRV-10 en/si/ta catalogs + GraphQL surface anchors present.")
    print("Native review remains UNVERIFIED / nativeReviewClaimed=false.")
    print("Still not claimed: native legal sign-off, full driver PWA, #28 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
