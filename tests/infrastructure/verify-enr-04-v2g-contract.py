"""Mac gate: ENR-04 V2G stays opt-in only; grid export / activation DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V49__v2g_demand_response_foundation.sql": [
        "CREATE TABLE v2g_program_enrollments",
        "Grid export and live bidirectional dispatch stay DISABLED",
        "grid_export_authorized BOOLEAN NOT NULL DEFAULT FALSE",
        "chk_v2g_export_gate CHECK (grid_export_authorized = FALSE)",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/load/V2gActivationMode.java": [
        "enum V2gActivationMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/load/V2gService.java": [
        "class V2gService",
        "V2gActivationMode.DISABLED",
        "ACTIVATION_MODE",
        "no grid export",
        "V2G/demand-response activation is DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/V2gStatusView.java": [
        "boolean gridExportAllowed",
        "boolean bidirectionalDispatchAllowed",
        "mode != V2gActivationMode.DISABLED",
        "false,\n                true",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/V2gGraphQlController.java": [
        "v2gStatus",
        "enrollV2gProgram",
        "Grid export and live bidirectional dispatch stay DISABLED",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "v2gStatus(organizationId: ID!): V2gStatus!",
        "gridExportAllowed: Boolean!",
        "bidirectionalDispatchAllowed: Boolean!",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/V2gGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "gridExportAllowed",
        "bidirectionalDispatchAllowed",
        "gridExportAuthorized",
        "isEqualTo(false)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/load/V2gServiceTests.java": [
        "class V2gServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/V2gMigrationTests.java": [
        "class V2gMigrationTests",
    ],
    "apps/operator-web/src/lib/v2g-policy.ts": [
        'V2gActivationMode = "DISABLED"',
        'V2G_ACTIVATION_MODE: V2gActivationMode = "DISABLED"',
        "mayAuthorizeGridExport",
        "mayDispatchBidirectionalSession",
        "return false;",
    ],
    "apps/operator-web/tests/v2g-policy.test.mjs": [
        "v2g-policy",
    ],
    "docs/audit/verification/enr-04/01-v2g-demand-response-foundation.md": [
        "V2gActivationMode.DISABLED",
        "V49__v2g_demand_response_foundation.sql",
    ],
    "docs/audit/verification/enr-04/03-v2g-graphql-surface.md": [
        "v2gStatus",
        "DISABLED",
    ],
    "docs/audit/verification/enr-04/04-v2g-tip-regression.md": [
        "Tip SHA",
        "V2gActivationMode.DISABLED",
        "No live grid export",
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

    gql = (
        root
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/V2gGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("v2gStatus.activationMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("v2gStatus.gridExportAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("v2gStatus.bidirectionalDispatchAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("enrollV2gProgram.gridExportAuthorized").entity(Boolean.class).isEqualTo(false)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/V2gStatusView.java"
    ).read_text(encoding="utf-8")
    if "false,\n                true\n        )" not in status:
        errors.append("V2gStatusView must keep bidirectionalDispatchAllowed false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"ENR-04 V2G contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("ENR-04 V2G tip contract OK (activation DISABLED; no live grid export).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
