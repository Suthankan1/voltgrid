"""Mac gate: INT-01 OCPI sandbox only — fixtures; no live partner claims; gates DISABLED."""
from __future__ import annotations

import json
import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V51__ocpi_readiness_foundation.sql": [
        "CREATE TABLE ocpi_credential_handshakes",
        "Live partner module sync stays DISABLED",
        "CONSTRAINT chk_ocpi_live_modules CHECK (modules_live_enabled = '')",
        "CONSTRAINT chk_ocpi_live_gate CHECK (live_sync_authorized = FALSE)",
        "live_sync_authorized always false",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/ocpi/OcpiActivationMode.java": [
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/ocpi/OcpiCredentialHandshake.java": [
        "live OCPI sync must stay unauthorized",
        "live OCPI modules must stay empty while DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/ocpi/OcpiReadinessService.java": [
        "ACTIVATION_MODE = OcpiActivationMode.DISABLED",
        "OCPI activation is DISABLED; sandbox credentials/version negotiation only",
        "live sync DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/OcpiStatusView.java": [
        "livePartnerSyncAllowed",
        "mode != OcpiActivationMode.DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "ocpiStatus(organizationId: ID!): OcpiStatus!",
        "negotiateSandboxOcpiCredentials",
        "Always false while OcpiActivationMode is DISABLED",
    ],
    "apps/operator-web/src/lib/ocpi-policy.ts": [
        'export type OcpiActivationMode = "DISABLED"',
        "maySyncLiveOcpiPartnerData",
        "return false",
        "interpretOcpiStatus",
    ],
    "apps/operator-web/src/lib/ocpi-api.ts": [
        "getOcpiSnapshot",
        "ocpiStatus",
        "ocpiCredentialHandshakes",
    ],
    "apps/operator-web/src/lib/ocpi-model.ts": [
        "buildOcpiModel",
    ],
    "apps/operator-web/src/app/(operator)/ocpi/page.tsx": [
        "getOcpiSnapshot",
        "OcpiView",
    ],
    "apps/operator-web/src/components/integrations/ocpi-view.tsx": [
        "OcpiView",
        "OcpiActivationMode stays DISABLED",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/ocpi/OcpiReadinessServiceTests.java": [
        "class OcpiReadinessServiceTests",
        "OcpiActivationMode.DISABLED",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/OcpiGraphQlControllerTests.java": [
        "class OcpiGraphQlControllerTests",
        'isEqualTo("DISABLED")',
        "livePartnerSyncAllowed",
    ],
    "apps/operator-web/tests/ocpi-policy.test.mjs": [
        "DISABLED",
        "gate interpretation refuses enabled live-sync echoes",
    ],
    "apps/operator-web/tests/ocpi-model.test.mjs": [
        "live handshakes ignore authorized sync echoes",
    ],
    "apps/operator-web/tests/ocpi-components.test.mjs": [
        "OcpiView renders live handshakes with activation disabled banner",
    ],
    "docs/audit/verification/int-01/01-ocpi-readiness.md": [
        "OcpiActivationMode.DISABLED",
        "no live partner module sync",
    ],
    "docs/audit/verification/int-01/03-ocpi-graphql-surface.md": [
        "activation DISABLED",
        "negotiateSandboxOcpiCredentials",
    ],
    "docs/audit/verification/int-01/04-ocpi-tip-regression.md": [
        "Tip SHA",
        "fixtures",
        "no partner claims",
        "CommercialActivationGate",
    ],
    "docs/audit/verification/int-01/05-operator-ocpi-ui.md": [
        "ocpiStatus",
        "ocpiCredentialHandshakes",
        "DISABLED",
    ],
    "tests/fixtures/int-01/ocpi-sandbox-handshake.fixture.json": [
        '"OcpiActivationMode": "DISABLED"',
        '"liveSyncAuthorized": false',
        "no live partner claims",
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

    fixture_path = root / "tests/fixtures/int-01/ocpi-sandbox-handshake.fixture.json"
    fixture = json.loads(fixture_path.read_text(encoding="utf-8"))
    gates = fixture.get("gates") or {}
    handshake = fixture.get("handshake") or {}
    if gates.get("OcpiActivationMode") != "DISABLED":
        errors.append("fixture gates.OcpiActivationMode must be DISABLED")
    if gates.get("liveSyncAuthorized") is not False:
        errors.append("fixture gates.liveSyncAuthorized must be false")
    if handshake.get("liveSyncAuthorized") is not False:
        errors.append("fixture handshake.liveSyncAuthorized must be false")
    if handshake.get("modulesLiveEnabled") not in ([], ""):
        errors.append("fixture handshake.modulesLiveEnabled must be empty")

    readiness = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/ocpi/OcpiReadinessService.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in readiness:
        errors.append("OcpiReadinessService must not wire CommercialActivationGate")

    controller = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/OcpiGraphQlController.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in controller:
        errors.append("OcpiGraphQlController must not wire CommercialActivationGate")

    status = (
        root / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/OcpiStatusView.java"
    ).read_text(encoding="utf-8")
    # livePartnerSyncAllowed derived from mode != DISABLED → false while DISABLED
    if "mode != OcpiActivationMode.DISABLED" not in status:
        errors.append("OcpiStatusView must derive livePartnerSyncAllowed from DISABLED gate")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"INT-01 OCPI contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "INT-01 OCPI tip contract OK "
        "(sandbox fixtures only; OcpiActivationMode DISABLED; no live partner claims)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
