"""Mac gate: AUTH-01 RFID/token management stays fingerprint-only on tip.

Static checks only — no physical reader, live charger, or commercial gate enablement.
"""
from __future__ import annotations

import sys
from pathlib import Path

REQUIRED = {
    "services/authorization-service/src/main/resources/db/migration/V3__authorization_token_tenant_lifecycle.sql": [
        "organization_id",
        "token_suffix",
    ],
    "services/authorization-service/src/main/java/com/voltgrid/authorization/application/token/AuthorizationTokenLifecycleService.java": [
        "Persists fingerprints only; never logs or stores raw RFID",
        "public IssuedAuthorizationToken issue(",
        "fingerprintService.fingerprint(rawToken)",
        "public AuthorizationTokenEntity revoke(",
        "public List<AuthorizationTokenEntity> listByOrganization(",
    ],
    "services/authorization-service/src/main/java/com/voltgrid/authorization/api/grpc/GrpcAuthorizationService.java": [
        "public void issueToken(",
        "public void assignToken(",
        "public void revokeToken(",
        "AUTHORIZATION_REASON_INACTIVE_TOKEN",
    ],
    "services/station-service/src/main/resources/graphql/station.graphqls": [
        "issueAuthorizationToken(input: IssueAuthorizationTokenInput!): IssuedAuthorizationToken!",
        "revokeAuthorizationToken(input: RevokeAuthorizationTokenInput!): Boolean!",
    ],
    "services/station-service/src/main/java/com/voltgrid/station/api/graphql/StationGraphQlController.java": [
        "public IssuedAuthorizationToken issueAuthorizationToken(",
        "public boolean revokeAuthorizationToken(",
        "Permission.TOKEN_MANAGE",
    ],
    "apps/operator-web/src/app/(operator)/admin/tokens/page.tsx": [
        "/admin/tokens",
        "tokenSuffix",
        "never stores raw RFID",
        "interpretRfidTokenGate",
        "commercialActivationWired",
        "liveAuthorizeMode",
    ],
    "apps/operator-web/src/lib/admin-api.ts": [
        "tokenSuffix",
    ],
    "services/authorization-service/src/test/java/com/voltgrid/authorization/application/token/AuthorizationTokenLifecycleServiceTests.java": [
        "class AuthorizationTokenLifecycleServiceTests",
    ],
    "docs/audit/verification/auth-01/01-rfid-token-lifecycle-foundation.md": [
        "AuthorizationTokenLifecycleService",
        "fingerprints only",
    ],
    "docs/audit/verification/auth-01/02-operator-token-graphql-surface.md": [
        "TOKEN_MANAGE",
        "/admin/tokens",
    ],
    "apps/operator-web/src/lib/rfid-token-policy.ts": [
        "RFID_LIVE_AUTHORIZE_MODE",
        "mayAuthorizeOnLiveCharger",
        "interpretRfidTokenGate",
        "commercialActivationWired: false",
    ],
    "apps/operator-web/tests/rfid-token-policy.test.mjs": [
        "RFID token gates refuse live authorize and commercial echoes",
        "inventory values stay suffix-only",
    ],
    "docs/audit/verification/auth-01/05-operator-tokens-ui.md": [
        "live charger authorize",
        "CommercialActivationGate stay DISABLED",
    ],
    "docs/audit/verification/auth-01/03-rfid-token-tip-regression.md": [
        "Tip SHA",
        "d3c11be8",
        "DISABLED",
        "fingerprint",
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

    readme = root / "docs/audit/verification/auth-01/README.md"
    if readme.is_file():
        if "03-rfid-token-tip-regression.md" not in readme.read_text(encoding="utf-8"):
            errors.append("auth-01/README.md: missing link to 03-rfid-token-tip-regression.md")
    else:
        errors.append("missing auth-01/README.md")

    lifecycle = (
        root
        / "services/authorization-service/src/main/java/com/voltgrid/authorization/application/token/AuthorizationTokenLifecycleService.java"
    )
    if lifecycle.is_file():
        text = lifecycle.read_text(encoding="utf-8")
        # crude smell: do not persist raw token fields
        if "setRawToken" in text or "raw_rfid" in text.lower():
            errors.append("AuthorizationTokenLifecycleService: must not persist raw RFID fields")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"AUTH-01 RFID/token contract failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("AUTH-01 lifecycle + GraphQL/UI anchors present (fingerprint-only).")
    print("TOKEN_MANAGE gates + suffix-only operator inventory still cited.")
    print("Still not claimed: physical RFID, offline list sync, #22 closure.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
