"""Mac gate: CORE-03 EVSE capability model stays wired fail-closed on tip.

Static checks only — does not invent hardware ratings or enable commercial gates.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V29__evse_capability_model_foundation.sql": [
        "CREATE TABLE station_evses",
        "rated_current_amps",
        "rated_power_kw",
        "supported_commands_json",
        "NULL means unknown",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/evse/ConnectorCapabilityValidator.java": [
        "isFullyUnknown()",
        "ratedCurrentAmps must be positive when known",
        "ratedPowerKw must be positive when known",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/evse/ConnectorCapability.java": [
        "public boolean isFullyUnknown()",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationGraphQlController.java": [
        "public StationConnectorView updateConnectorCapability(",
        "expectedCapabilityVersion",
        '"CONNECTOR_CAPABILITY_UPDATED"',
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/UpdateConnectorCapabilityInput.java": [
        "expectedCapabilityVersion",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "updateConnectorCapability(input: UpdateConnectorCapabilityInput!): StationConnector!",
        "expectedCapabilityVersion: Int!",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/command/ConnectorCommandCapabilityGate.java": [
        "unknown or missing supported_commands_json never enables remote commands",
        "if (raw == null || raw.isBlank())",
        "return false",
        "ACTION_REQUEST_START",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/evse/ConnectorCapabilityValidatorTests.java": [
        "class ConnectorCapabilityValidatorTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/EvseCapabilityMigrationTests.java": [
        "class EvseCapabilityMigrationTests",
        "station_evses",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/command/ConnectorCommandCapabilityGateTests.java": [
        "class ConnectorCommandCapabilityGateTests",
    ],
    "docs/audit/verification/core-03/01-evse-capability-foundation.md": [
        "ConnectorCapabilityValidator",
        "V29__evse_capability_model_foundation.sql",
    ],
    "docs/audit/verification/core-03/02-connector-capability-graphql-update.md": [
        "updateConnectorCapability",
        "expectedCapabilityVersion",
    ],
    "docs/audit/verification/core-03/03-evse-capability-tip-regression.md": [
        "Tip SHA",
        "07751620",
        "DISABLED",
        "ConnectorCommandCapabilityGate",
    ],
    "docs/audit/verification/core-03/04-connector-capability-operator-ui.md": [
        "Tip SHA",
        "a3ddb449",
        "updateConnectorCapability",
        "DISABLED",
        "ADMIN_NAV",
    ],
    "apps/operator-web/src/lib/connector-capability-policy.ts": [
        'HARDWARE_VERIFICATION_MODE: HardwareVerificationMode = "DISABLED"',
        "mayInventMissingRatings",
    ],
    "apps/operator-web/src/lib/connector-capability-actions.ts": [
        "submitConnectorCapabilityUpdate",
        "expectedCapabilityVersion",
    ],
    "apps/operator-web/src/components/stations/connector-capability-form.tsx": [
        "Save capability metadata",
        "Unknown if blank",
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

    readme = root / "docs/audit/verification/core-03/README.md"
    if readme.is_file():
        readme_text = readme.read_text(encoding="utf-8")
        if "03-evse-capability-tip-regression.md" not in readme_text:
            errors.append("core-03/README.md: missing link to 03-evse-capability-tip-regression.md")
        if "04-connector-capability-operator-ui.md" not in readme_text:
            errors.append("core-03/README.md: missing link to 04-connector-capability-operator-ui.md")
    else:
        errors.append("missing core-03/README.md")

    # Fail-closed: blank supported_commands must not enable
    gate = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/application/command/ConnectorCommandCapabilityGate.java"
    )
    if gate.is_file():
        text = gate.read_text(encoding="utf-8")
        if "return true" in text and "raw == null || raw.isBlank()" in text:
            # ensure blank path returns false before any true
            blank_idx = text.find("raw == null || raw.isBlank()")
            false_idx = text.find("return false", blank_idx)
            if false_idx < 0 or false_idx - blank_idx > 200:
                errors.append(
                    "ConnectorCommandCapabilityGate: blank supported_commands_json must return false promptly"
                )

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"CORE-03 EVSE capability contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("CORE-03 capability foundation + GraphQL update anchors present.")
    print("Command capability gate remains fail-closed on unknown JSON.")
    print("Operator capability UI anchors present (hardware verification still DISABLED).")
    print("Still not claimed: hardware verification, #20 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
