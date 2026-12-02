"""Mac gate: PAY-02 licensed gateway stays sandbox-only; live capture DISABLED."""
from __future__ import annotations

import re
import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V56__licensed_gateway_foundation.sql": [
        "Live provider capture stays DISABLED",
        "No PAN/CVV columns",
        "live_capture_authorized BOOLEAN NOT NULL DEFAULT FALSE",
        "chk_lgw_live_gate CHECK (live_capture_authorized = FALSE)",
        "HOSTED_CARD_CHECKOUT",
        "BANK_ACCOUNT_REDIRECT",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/gateway/GatewayLiveMode.java": [
        "enum GatewayLiveMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/gateway/LicensedGatewayService.java": [
        "class LicensedGatewayService",
        "GatewayLiveMode.DISABLED",
        "LIVE_MODE",
        "SANDBOX_CALLBACK_SECRET",
        "sandbox intents only",
        "no live provider",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/LicensedGatewayStatusView.java": [
        "boolean liveCaptureAllowed",
        "boolean sandboxIntentsAllowed",
        "boolean panCvvAccepted",
        "mode != GatewayLiveMode.DISABLED",
        "false,",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/LicensedGatewayGraphQlController.java": [
        "licensedGatewayStatus",
        "createSandboxLicensedGatewayIntent",
        "applyLicensedGatewaySandboxCallback",
        "Live capture stays DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "licensedGatewayStatus(organizationId: ID!): LicensedGatewayStatus!",
        "liveCaptureAllowed: Boolean!",
        "panCvvAccepted: Boolean!",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/LicensedGatewayGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "liveCaptureAllowed",
        "panCvvAccepted",
        "isEqualTo(false)",
        "sandboxIntentsAllowed",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/gateway/LicensedGatewayServiceTests.java": [
        "class LicensedGatewayServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/LicensedGatewayMigrationTests.java": [
        "class LicensedGatewayMigrationTests",
    ],
    "apps/operator-web/src/lib/gateway-policy.ts": [
        'GatewayLiveMode = "DISABLED"',
        'GATEWAY_LIVE_MODE: GatewayLiveMode = "DISABLED"',
        "mayCaptureLiveGatewayPayment",
        "mayStoreRawCardData",
        "return false;",
    ],
    "apps/operator-web/tests/gateway-policy.test.mjs": [
        "gateway-policy",
    ],
    "docs/audit/verification/pay-02/01-licensed-gateway-foundation.md": [
        "GatewayLiveMode.DISABLED",
        "V56__licensed_gateway_foundation.sql",
    ],
    "docs/audit/verification/pay-02/03-licensed-gateway-graphql-surface.md": [
        "licensedGatewayStatus",
        "liveCaptureAllowed=false",
    ],
    "docs/audit/verification/pay-02/04-licensed-gateway-tip-regression.md": [
        "Tip SHA",
        "GatewayLiveMode.DISABLED",
        "no live payments",
    ],
}

PAN_COL_RE = re.compile(r"\b(pan|cvv|card_number|cvc)\b", re.I)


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

    v56 = (
        root
        / "services/station-service/src/main/resources/db/migration/V56__licensed_gateway_foundation.sql"
    ).read_text(encoding="utf-8")
    # forbid actual PAN/CVV column definitions (comments mentioning PAN/CVV are OK)
    for line in v56.splitlines():
        stripped = line.strip()
        if stripped.startswith("--"):
            continue
        if PAN_COL_RE.search(stripped) and ("VARCHAR" in stripped.upper() or "TEXT" in stripped.upper()):
            errors.append(f"V56 must not store PAN/CVV columns: {stripped}")

    gql = (
        root
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/LicensedGatewayGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("licensedGatewayStatus.liveMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("licensedGatewayStatus.liveCaptureAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("licensedGatewayStatus.panCvvAccepted").entity(Boolean.class).isEqualTo(false)',
        '.path("createSandboxLicensedGatewayIntent.liveCaptureAuthorized").entity(Boolean.class).isEqualTo(false)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/LicensedGatewayStatusView.java"
    ).read_text(encoding="utf-8")
    if "mode != GatewayLiveMode.DISABLED" not in status or "false," not in status:
        errors.append("LicensedGatewayStatusView must keep liveCaptureAllowed/panCvv fail-closed")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"PAY-02 gateway contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("PAY-02 licensed gateway tip contract OK (sandbox only; live capture DISABLED).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
