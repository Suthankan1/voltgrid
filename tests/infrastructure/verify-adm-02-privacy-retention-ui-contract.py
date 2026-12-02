"""Mac gate: ADM-02 operator privacy UI stays counsel-unverified; purge DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "apps/operator-web/src/lib/privacy-retention-policy.ts": [
        'CounselVerificationMode = "UNVERIFIED_BY_COUNSEL"',
        "mayPurgePersonalData",
        "interpretPrivacyRetentionStatus",
        "return false",
    ],
    "apps/operator-web/src/lib/privacy-retention-api.ts": [
        "getPrivacyRetentionSnapshot",
        "privacyRetentionStatus",
        "dryRunPublishedOutboxRetention",
    ],
    "apps/operator-web/src/lib/privacy-retention-model.ts": [
        "buildPrivacyRetentionModel",
        "rowsDeletedHonest",
    ],
    "apps/operator-web/src/app/(operator)/privacy/page.tsx": [
        "getPrivacyRetentionSnapshot",
        "PrivacyRetentionView",
    ],
    "apps/operator-web/src/components/admin/privacy-retention-view.tsx": [
        "PrivacyRetentionView",
        "UNVERIFIED_BY_COUNSEL",
        "Destructive purge",
    ],
    "apps/operator-web/tests/privacy-retention-policy.test.mjs": [
        "privacy retention purge stays disabled",
        "gate interpretation refuses counsel-verified purge echoes",
    ],
    "apps/operator-web/tests/privacy-retention-model.test.mjs": [
        "live dry-run keeps purge disabled and rowsDeleted false",
    ],
    "apps/operator-web/tests/privacy-retention-components.test.mjs": [
        "PrivacyRetentionView renders dry-run with purge disabled banner",
    ],
    "docs/audit/verification/adm-02/05-operator-privacy-retention-ui.md": [
        "privacyRetentionStatus",
        "dryRunPublishedOutboxRetention",
        "UNVERIFIED_BY_COUNSEL",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/PrivacyRetentionStatusView.java": [
        '"UNVERIFIED_BY_COUNSEL"',
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "privacyRetentionStatus(organizationId: ID!): PrivacyRetentionStatus!",
        "dryRunPublishedOutboxRetention(organizationId: ID!, retentionWindowHours: Int!): PrivacyRetentionDryRun!",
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

    readme = root / "docs/audit/verification/adm-02/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        if "05-operator-privacy-retention-ui.md" not in text:
            errors.append("adm-02/README.md: missing link to 05-operator-privacy-retention-ui.md")
    else:
        errors.append("missing adm-02/README.md")

    policy = root / "apps/operator-web/src/lib/privacy-retention-policy.ts"
    if policy.is_file():
        text = policy.read_text(encoding="utf-8")
        if 'COUNSEL_VERIFICATION_MODE: CounselVerificationMode = "VERIFIED"' in text:
            errors.append("privacy-retention-policy must keep COUNSEL_VERIFICATION_MODE UNVERIFIED_BY_COUNSEL")
        if "mayPurgePersonalData" in text and "return true" in text.split("mayPurgePersonalData")[1][:80]:
            errors.append("mayPurgePersonalData must stay false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"ADM-02 privacy retention UI contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "ADM-02 privacy retention UI tip contract OK "
        "(counsel UNVERIFIED_BY_COUNSEL; destructive purge DISABLED)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
