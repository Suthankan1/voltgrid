"""Mac gate: PAY-01 versioned tariffs stay quote-only; payment capture DISABLED."""
from __future__ import annotations

import re
import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V30__versioned_tariff_engine_foundation.sql": [
        "CREATE TABLE tariff_versions",
        "CREATE TABLE tariff_quote_snapshots",
        "CommercialActivationGate remains unwired",
        "No payment gateway wiring",
        "currency = 'LKR'",
        "HALF_UP_SCALE_2",
        "append-only",
        "REVOKE UPDATE, DELETE, TRUNCATE ON TABLE tariff_quote_snapshots",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/tariff/TariffBillCalculator.java": [
        "class TariffBillCalculator",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/tariff/TariffVersionSelector.java": [
        "class TariffVersionSelector",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/tariff/TariffVersionLifecycleService.java": [
        "class TariffVersionLifecycleService",
        "Does not consult CommercialActivationGate",
        "immutable tariff versions",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/tariff/TariffQuoteService.java": [
        "class TariffQuoteService",
        "immutable pre-session quotes",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/TariffGraphQlController.java": [
        "tariffVersions",
        "createTariffQuote",
        "payment capture stays disabled",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/TariffQuoteView.java": [
        "boolean paymentCaptureEnabled",
        "false\n        );",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "createTariffQuote(input: CreateTariffQuoteInput!): TariffQuote!",
        "paymentCaptureEnabled: Boolean!",
        "paymentCaptureEnabled remains false",
        "CommercialActivationGate stays unwired",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/TariffGraphQlControllerTests.java": [
        "paymentCaptureEnabled",
        '.path("createTariffQuote.paymentCaptureEnabled").entity(Boolean.class).isEqualTo(false)',
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/tariff/TariffBillCalculatorTests.java": [
        "class TariffBillCalculatorTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/tariff/TariffQuoteServiceTests.java": [
        "class TariffQuoteServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/VersionedTariffEngineMigrationTests.java": [
        "class VersionedTariffEngineMigrationTests",
    ],
    "docs/audit/verification/pay-01/01-versioned-tariff-engine-foundation.md": [
        "V30__versioned_tariff_engine_foundation.sql",
        "CommercialActivationGate",
    ],
    "docs/audit/verification/pay-01/02-tariff-quote-graphql-surface.md": [
        "createTariffQuote",
        "paymentCaptureEnabled",
    ],
    "docs/audit/verification/pay-01/03-versioned-tariff-tip-regression.md": [
        "Tip SHA",
        "paymentCaptureEnabled",
        "CommercialActivationGate",
    ],
}

PAYMENT_ENABLE_RE = re.compile(
    r"paymentCaptureEnabled\s*=\s*true|paymentCaptureEnabled\(\s*true\s*\)",
    re.I,
)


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

    quote_view = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/TariffQuoteView.java"
    ).read_text(encoding="utf-8")
    if "false\n        );" not in quote_view:
        errors.append("TariffQuoteView.from must hard-code paymentCaptureEnabled=false")
    if PAYMENT_ENABLE_RE.search(quote_view):
        errors.append("TariffQuoteView must not enable payment capture")

    controller = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/TariffGraphQlController.java"
    ).read_text(encoding="utf-8")
    if "CommercialActivationGate" in controller and "wire" in controller.lower():
        # allow comments saying unwired; forbid imports
        if "import" in controller and "CommercialActivationGate" in controller:
            errors.append("TariffGraphQlController must not import CommercialActivationGate")

    if "import com.voltgrid.station.application.compliance.CommercialActivationGate" in controller:
        errors.append("TariffGraphQlController must not wire CommercialActivationGate")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"PAY-01 tariff contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("PAY-01 versioned tariff tip contract OK (payment capture DISABLED; no live payments).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
