"""Mac gate: MIC-01 micromobility — BatterySwapMode DISABLED; two/three-wheeler only."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/java/com/voltgrid/station/domain/micromobility/BatterySwapMode.java": [
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/micromobility/MicromobilityService.java": [
        "BATTERY_SWAP_MODE = BatterySwapMode.DISABLED",
        "BatterySwapMode#DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/infrastructure/persistence/jpa/JpaMicromobilityStore.java": [
        "class JpaMicromobilityStore",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/MicromobilityGraphQlController.java": [
        "micromobilityStatus",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/MicromobilityStatusView.java": [
        "BatterySwapMode mode = MicromobilityService.BATTERY_SWAP_MODE",
        "mode != BatterySwapMode.DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "micromobilityStatus(organizationId: ID!): MicromobilityStatus!",
        "batterySwapMode: String!",
        "Always false while BatterySwapMode is DISABLED",
    ],
    "apps/driver-web/src/lib/micromobility-policy.ts": [
        'export type BatterySwapMode = "DISABLED"',
        'export const BATTERY_SWAP_MODE: BatterySwapMode = "DISABLED"',
        "mayActivateBatterySwap",
        "TWO_WHEELER",
        "THREE_WHEELER",
    ],
    "apps/driver-web/tests/micromobility-policy.test.mjs": [
        'policy.BATTERY_SWAP_MODE, "DISABLED"',
        "mayActivateBatterySwap(), false",
        'isMicromobilityClass("PASSENGER_CAR"), false',
    ],
    "docs/audit/verification/mic-01/01-micromobility-foundation.md": [
        "BatterySwapMode.DISABLED",
    ],
    "docs/audit/verification/mic-01/02-jpa-micromobility-store.md": [
        "BatterySwapMode.DISABLED",
    ],
    "docs/audit/verification/mic-01/03-micromobility-graphql-surface.md": [
        "batterySwapMode=DISABLED",
    ],
    "apps/operator-web/src/lib/micromobility-policy.ts": [
        'BatterySwapMode = "DISABLED"',
        'BATTERY_SWAP_MODE: BatterySwapMode = "DISABLED"',
        "mayActivateBatterySwap",
        "interpretMicromobilityStatus",
        "return false;",
    ],
    "apps/operator-web/src/lib/micromobility-api.ts": [
        "getMicromobilitySnapshot",
        "micromobilityStatus",
        "micromobilityEvseCapabilities",
    ],
    "apps/operator-web/src/lib/micromobility-model.ts": [
        "buildMicromobilityModel",
        "needs-evse",
    ],
    "apps/operator-web/src/app/(operator)/micromobility/page.tsx": [
        "getMicromobilitySnapshot",
        "MicromobilityView",
    ],
    "apps/operator-web/src/components/energy/micromobility-view.tsx": [
        "MicromobilityView",
        "BatterySwapMode stays DISABLED",
    ],
    "apps/operator-web/tests/micromobility-policy.test.mjs": [
        "micromobility-policy",
        "gate interpretation refuses enabled battery-swap echoes",
    ],
    "apps/operator-web/tests/micromobility-model.test.mjs": [
        "needs-evse when status loads without station/evse",
        "live capabilities keep battery swap disabled",
    ],
    "apps/operator-web/tests/micromobility-components.test.mjs": [
        "MicromobilityView renders live capabilities with battery swap disabled banner",
    ],
    "docs/audit/verification/mic-01/05-operator-micromobility-ui.md": [
        "micromobilityStatus",
        "micromobilityEvseCapabilities",
        "DISABLED",
    ],
    "docs/audit/verification/mic-01/04-micromobility-tip-regression.md": [
        "Tip SHA",
        "BatterySwapMode.DISABLED",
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
        / "services/station-service/src/main/java/com/voltgrid/station/application/micromobility/MicromobilityService.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in service:
        errors.append("MicromobilityService must not wire CommercialActivationGate")

    if "BATTERY_SWAP_MODE = BatterySwapMode.DISABLED" not in service:
        errors.append("BATTERY_SWAP_MODE must stay DISABLED")

    controller = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/MicromobilityGraphQlController.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in controller:
        errors.append("MicromobilityGraphQlController must not wire CommercialActivationGate")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"MIC-01 micromobility contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        "MIC-01 micromobility tip contract OK "
        "(BatterySwapMode DISABLED; two/three-wheeler; no swap activation)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
