"""Mac gate: DRV-08 reservations stay local-hold only; charger-confirmed DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V40__reservation_foundation.sql": [
        "CREATE TABLE reservations",
        "Charger-confirmed / OCPI reservation stays DISABLED",
        "not a charger-confirmed guarantee",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/reservation/ChargerConfirmedReservationMode.java": [
        "enum ChargerConfirmedReservationMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/reservation/ReservationService.java": [
        "class ReservationService",
        "ChargerConfirmedReservationMode.DISABLED",
        "CHARGER_CONFIRMED_MODE",
        "payment capture DISABLED",
        "Charger-confirmed reservations are DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/ReservationGateStatusView.java": [
        "boolean chargerConfirmedEnabled",
        "boolean paymentCaptureEnabled",
        "ChargerConfirmedReservationMode.DISABLED",
        "false,\n                ReservationService.DEFAULT_FEE_DISCLOSURE",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/ReservationView.java": [
        "boolean chargerConfirmed",
        "ChargerConfirmedReservationMode.DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/ReservationGraphQlController.java": [
        "reservationGateStatus",
        "requestReservation",
        "cancelReservation",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "reservationGateStatus(organizationId: ID!): ReservationGateStatus!",
        "chargerConfirmedMode stays DISABLED",
        "chargerConfirmed: Boolean!",
        "paymentCaptureEnabled: Boolean!",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/ReservationGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "chargerConfirmedEnabled",
        "chargerConfirmed",
        "isEqualTo(false)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/reservation/ReservationServiceTests.java": [
        "class ReservationServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/ReservationMigrationTests.java": [
        "class ReservationMigrationTests",
    ],
    "apps/driver-web/src/lib/reservation-policy.ts": [
        'ChargerConfirmedReservationMode = "DISABLED"',
        'CHARGER_CONFIRMED_RESERVATION_MODE: ChargerConfirmedReservationMode = "DISABLED"',
        "mayClaimChargerConfirmedHold",
        "payment capture DISABLED",
    ],
    "apps/driver-web/tests/reservation-policy.test.mjs": [
        "reservation-policy",
    ],
    "docs/audit/verification/drv-08/01-reservations-foundation.md": [
        "ChargerConfirmedReservationMode.DISABLED",
        "V40__reservation_foundation.sql",
    ],
    "docs/audit/verification/drv-08/03-reservation-graphql-surface.md": [
        "reservationGateStatus",
        "chargerConfirmedMode",
    ],
    "docs/audit/verification/drv-08/04-reservations-tip-regression.md": [
        "Tip SHA",
        "ChargerConfirmedReservationMode.DISABLED",
        "never a charger guarantee",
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
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/ReservationGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("reservationGateStatus.chargerConfirmedMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("reservationGateStatus.chargerConfirmedEnabled").entity(Boolean.class).isEqualTo(false)',
        '.path("driverReservations[0].chargerConfirmed").entity(Boolean.class).isEqualTo(false)',
        '.path("requestReservation.chargerConfirmed").entity(Boolean.class).isEqualTo(false)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    gate = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/ReservationGateStatusView.java"
    ).read_text(encoding="utf-8")
    if "false,\n                ReservationService.DEFAULT_FEE_DISCLOSURE\n        )" not in gate:
        errors.append("ReservationGateStatusView must keep paymentCaptureEnabled false")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"DRV-08 reservations contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("DRV-08 reservations tip contract OK (charger-confirmed DISABLED; payment capture off).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
