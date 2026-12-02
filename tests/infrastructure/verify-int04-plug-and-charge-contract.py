"""Mac gate: INT-04 Plug & Charge stays PlugAndChargeActivationMode.DISABLED.

Static checks only — no production activation, certificate issuance, or commercial enablement.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/authorization-service/src/main/resources/db/migration/V4__plug_and_charge_readiness_foundation.sql": [
        "plug",
    ],
    "services/authorization-service/src/main/java/com/voltgrid/authorization/domain/pnc/PlugAndChargeActivationMode.java": [
        "enum PlugAndChargeActivationMode",
        "DISABLED",
    ],
    "services/authorization-service/src/main/java/com/voltgrid/authorization/application/pnc/PlugAndChargeReadinessService.java": [
        "ACTIVATION_MODE = PlugAndChargeActivationMode.DISABLED",
        "production activation remains DISABLED",
    ],
    "services/authorization-service/src/main/java/com/voltgrid/authorization/infrastructure/persistence/JpaPlugAndChargeStore.java": [
        "class JpaPlugAndChargeStore",
        "PlugAndChargeActivationMode.DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/PlugAndChargeGraphQlController.java": [
        "Production activation and live session authorization stay DISABLED",
        "plugAndChargeStatus",
        "activatePlugAndChargeProduction",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "plugAndChargeStatus",
        "activatePlugAndChargeProduction",
    ],
    "apps/operator-web/src/lib/plug-and-charge-policy.ts": [
        'PlugAndChargeActivationMode = "DISABLED"',
        "PLUG_AND_CHARGE_ACTIVATION_MODE",
        "mayActivatePlugAndChargeProduction",
        "mayIssueProductionCertificates",
    ],
    "apps/operator-web/tests/plug-and-charge-policy.test.mjs": [
        "PLUG_AND_CHARGE_ACTIVATION_MODE",
        "DISABLED",
        "mayActivatePlugAndChargeProduction",
    ],
    "services/authorization-service/src/test/java/com/voltgrid/authorization/application/pnc/PlugAndChargeReadinessServiceTests.java": [
        "class PlugAndChargeReadinessServiceTests",
        "PlugAndChargeActivationMode.DISABLED",
    ],
    "docs/audit/verification/int-04/01-plug-and-charge-readiness.md": [
        "PlugAndChargeActivationMode.DISABLED",
    ],
    "docs/audit/verification/int-04/02-jpa-plug-and-charge-store.md": [
        "JpaPlugAndChargeStore",
        "DISABLED",
    ],
    "docs/audit/verification/int-04/03-plug-and-charge-graphql-surface.md": [
        "plugAndChargeStatus",
        "DISABLED",
    ],
    "docs/audit/verification/int-04/04-plug-and-charge-tip-regression.md": [
        "Tip SHA",
        "07751620",
        "DISABLED",
        "PlugAndChargeActivationMode",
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

    readme = root / "docs/audit/verification/int-04/README.md"
    if readme.is_file():
        text = readme.read_text(encoding="utf-8")
        for link in (
            "01-plug-and-charge-readiness.md",
            "02-jpa-plug-and-charge-store.md",
            "03-plug-and-charge-graphql-surface.md",
            "04-plug-and-charge-tip-regression.md",
        ):
            if link not in text:
                errors.append(f"int-04/README.md: missing link to {link}")
    else:
        errors.append("missing int-04/README.md")

    service = (
        root
        / "services/authorization-service/src/main/java/com/voltgrid/authorization/application/pnc/PlugAndChargeReadinessService.java"
    )
    if service.is_file():
        text = service.read_text(encoding="utf-8")
        if "ACTIVATION_MODE = PlugAndChargeActivationMode.ENABLED" in text:
            errors.append("PlugAndChargeReadinessService: activation must stay DISABLED")

    policy = root / "apps/operator-web/src/lib/plug-and-charge-policy.ts"
    if policy.is_file():
        text = policy.read_text(encoding="utf-8")
        if 'PLUG_AND_CHARGE_ACTIVATION_MODE: PlugAndChargeActivationMode = "ENABLED"' in text:
            errors.append("plug-and-charge-policy must keep activation DISABLED")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"INT-04 Plug & Charge contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("INT-04 V4 + JpaPlugAndChargeStore + GraphQL PnC anchors present.")
    print("PlugAndChargeActivationMode stays DISABLED; no production activation.")
    print("Still not claimed: ISO 15118 live sessions, CommercialActivation, #61 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
