"""Mac gate: PAY-03 LANKAQR — LankaQrCaptureMode DISABLED; sandbox intents only."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V54__lankaqr_foundation.sql": [
        "CREATE TABLE lankaqr_payment_intents",
        "Live acquirer capture stays DISABLED",
        "live_capture_authorized BOOLEAN NOT NULL DEFAULT FALSE",
        "CHECK (live_capture_authorized = FALSE)",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/lankaqr/LankaQrCaptureMode.java": [
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/lankaqr/LankaQrService.java": [
        "CAPTURE_MODE = LankaQrCaptureMode.DISABLED",
        "LANKAQR capture is DISABLED; sandbox intents only; no live acquirer calls",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/LankaQrStatusView.java": [
        "LankaQrService.CAPTURE_MODE",
        "mode != LankaQrCaptureMode.DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/LankaQrGraphQlController.java": [
        "Live acquirer capture stays DISABLED",
        "lankaQrStatus",
        "createSandboxLankaQrIntent",
        "expireLankaQrIntent",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "lankaQrStatus(organizationId: ID!): LankaQrStatus!",
        "createSandboxLankaQrIntent(input: CreateSandboxLankaQrIntentInput!): LankaQrPaymentIntent!",
        "Always false while LankaQrCaptureMode is DISABLED",
        "liveCaptureAllowed: Boolean!",
    ],
    "apps/operator-web/src/lib/lankaqr-policy.ts": [
        'export type LankaQrCaptureMode = "DISABLED"',
        "mayCallLiveAcquirer",
        "mayCaptureLiveQrPayment",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/lankaqr/LankaQrServiceTests.java": [
        "class LankaQrServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/LankaQrGraphQlControllerTests.java": [
        "class LankaQrGraphQlControllerTests",
    ],
    "apps/operator-web/tests/lankaqr-policy.test.mjs": [
        "DISABLED",
    ],
    "docs/audit/verification/pay-03/01-lankaqr-foundation.md": [
        "LankaQrCaptureMode.DISABLED",
    ],
    "docs/audit/verification/pay-03/03-lankaqr-graphql-surface.md": [
        "`captureMode=DISABLED`",
        "`liveCaptureAllowed=false`",
    ],
    "docs/audit/verification/pay-03/04-lankaqr-tip-regression.md": [
        "Tip SHA",
        "LankaQrCaptureMode.DISABLED",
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

    service = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/lankaqr/LankaQrService.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in service:
        errors.append("LankaQrService must not wire CommercialActivationGate")

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/LankaQrStatusView.java"
    ).read_text(encoding="utf-8")
    body = status.split("current()", 1)[-1]
    if "true,\n                true" in body:
        errors.append("LankaQrStatusView must not hard-code liveCaptureAllowed true")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"PAY-03 LANKAQR contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "PAY-03 LANKAQR tip contract OK "
        "(capture DISABLED; sandbox intents only; no live acquirer)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
