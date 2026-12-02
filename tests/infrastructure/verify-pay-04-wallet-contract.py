"""Mac gate: PAY-04 wallet stays sandbox ledger; live money movement DISABLED."""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/station-service/src/main/resources/db/migration/V53__wallet_foundation.sql": [
        "CREATE TABLE wallet_accounts",
        "Live top-up/capture/payout stays DISABLED",
        "live_money_movement_authorized BOOLEAN NOT NULL DEFAULT FALSE",
        "chk_wallet_live_gate CHECK (live_money_movement_authorized = FALSE)",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/domain/wallet/WalletLiveMode.java": [
        "enum WalletLiveMode",
        "DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/application/wallet/WalletService.java": [
        "class WalletService",
        "WalletLiveMode.DISABLED",
        "LIVE_MODE",
        "live payout DISABLED",
        "Wallet live mode is DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/WalletStatusView.java": [
        "boolean liveMoneyMovementAllowed",
        "boolean sandboxLedgerAllowed",
        "mode != WalletLiveMode.DISABLED",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/WalletAccountView.java": [
        "boolean liveMoneyMovementAuthorized",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/WalletGraphQlController.java": [
        "walletStatus",
        "openSandboxWallet",
        "creditSandboxWallet",
        "holdSandboxWallet",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "walletStatus(organizationId: ID!): WalletStatus!",
        "Always false while WalletLiveMode is DISABLED",
        "liveMoneyMovementAllowed: Boolean!",
        "sandboxLedgerAllowed: Boolean!",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/api/graphql/WalletGraphQlControllerTests.java": [
        'isEqualTo("DISABLED")',
        "liveMoneyMovementAllowed",
        "liveMoneyMovementAuthorized",
        "isEqualTo(false)",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/application/wallet/WalletServiceTests.java": [
        "class WalletServiceTests",
    ],
    "services/station-service/src/test/java/com/voltgrid/station/persistence/WalletMigrationTests.java": [
        "class WalletMigrationTests",
    ],
    "apps/operator-web/src/lib/wallet-policy.ts": [
        'WalletLiveMode = "DISABLED"',
        'WALLET_LIVE_MODE: WalletLiveMode = "DISABLED"',
        "mayPayoutOrTopUpLive",
        "mayCaptureLive",
        "return false;",
    ],
    "apps/operator-web/tests/wallet-policy.test.mjs": [
        "wallet-policy",
    ],
    "docs/audit/verification/pay-04/01-wallet-foundation.md": [
        "WalletLiveMode.DISABLED",
        "V53__wallet_foundation.sql",
    ],
    "docs/audit/verification/pay-04/03-wallet-graphql-surface.md": [
        "walletStatus",
        "WalletLiveMode.DISABLED",
    ],
    "docs/audit/verification/pay-04/04-wallet-tip-regression.md": [
        "Tip SHA",
        "WalletLiveMode.DISABLED",
        "No live top-up/capture/payout",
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
        / "services/station-service/src/test/java/com/voltgrid/station/api/graphql/WalletGraphQlControllerTests.java"
    ).read_text(encoding="utf-8")
    for assert_snip in (
        '.path("walletStatus.liveMode").entity(String.class).isEqualTo("DISABLED")',
        '.path("walletStatus.liveMoneyMovementAllowed").entity(Boolean.class).isEqualTo(false)',
        '.path("openSandboxWallet.liveMoneyMovementAuthorized").entity(Boolean.class).isEqualTo(false)',
        '.path("creditSandboxWallet.liveMoneyMovementAuthorized").entity(Boolean.class).isEqualTo(false)',
        '.path("holdSandboxWallet.liveMoneyMovementAuthorized").entity(Boolean.class).isEqualTo(false)',
    ):
        if assert_snip not in gql:
            errors.append(f"GraphQL test missing fail-closed assert: {assert_snip}")

    status = (
        root
        / "services/station-service/src/main/java/com/voltgrid/station/api/graphql/WalletStatusView.java"
    ).read_text(encoding="utf-8")
    if "mode != WalletLiveMode.DISABLED" not in status:
        errors.append("WalletStatusView must gate liveMoneyMovementAllowed on DISABLED")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"PAY-04 wallet contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("PAY-04 wallet tip contract OK (live mode DISABLED; sandbox ledger only).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
