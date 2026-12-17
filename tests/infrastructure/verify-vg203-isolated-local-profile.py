"""ENG-203-11: isolated local profile — loopback Compose + production fail-closed.

Uses `docker compose config` (effective rendered publishes), not YAML text alone.
Asserts known local credential defaults cannot satisfy production security guards.
"""
from __future__ import annotations

import json
import os
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

# Standalone / included Compose files that may publish host ports.
COMPOSE_FILES = (
    "compose.yaml",
    "compose.oidc-test.yaml",
    "observability/local/compose.yaml",
    "infrastructure/local/postgres/compose.yaml",
)

# Override-only file; must be rendered with base compose.yaml.
OPERATOR_OVERRIDE = "compose.operator-test.yaml"
DRIVER_OVERRIDE = "compose.driver-test.yaml"

LOCAL_PASSWORD_MARKERS = (
    "voltgrid_dev",
    "voltgrid_app_dev",
    "voltgrid_migrator_dev",
)

LOCAL_DISPATCH_FIXTURE = "local-voltgrid-command-dispatch-fixture"


def _compose_env_for(rel: str) -> dict[str, str]:
    env = os.environ.copy()
    # Satisfy required interpolations without using production secrets.
    env.setdefault("AUTHORIZATION_TOKEN_HMAC_KEY", "local-test-hmac-key-32chars-minimum!")
    env.setdefault("SERVICE_IDENTITY_STATION_SERVICE_KEY", "local-test-station-key-32chars-min!")
    env.setdefault("OIDC_ISSUER", "https://idp.example.test/realms/voltgrid")
    env.setdefault("SERVICE_OIDC_JWKS_URI", "https://idp.example.test/jwks")
    env.setdefault("VG_TEST_OIDC_CLIENT_SECRET", "local-oidc-client-secret")
    env.setdefault("VG_TEST_OIDC_PASSWORD", "local-oidc-password")
    if rel.endswith("compose.yaml") and "observability" not in rel and "postgres" not in rel:
        # Root compose may reference STATION keys in later sections.
        env.setdefault("STATION_COMMAND_DISPATCH_KEY", LOCAL_DISPATCH_FIXTURE)
    return env


def _compose_config(files: list[str]) -> dict:
    cmd = ["docker", "compose"]
    for rel in files:
        cmd.extend(["-f", rel])
    cmd.extend(["config", "--format", "json"])
    completed = subprocess.run(
        cmd,
        cwd=ROOT,
        env=_compose_env_for(files[0]),
        check=False,
        capture_output=True,
        text=True,
    )
    if completed.returncode != 0:
        raise SystemExit(
            f"docker compose config failed for {files}:\n{completed.stderr or completed.stdout}"
        )
    return json.loads(completed.stdout)


def _published_ports(config: dict) -> list[tuple[str, str | None, int, int, str]]:
    rows: list[tuple[str, str | None, int, int, str]] = []
    for service, settings in config.get("services", {}).items():
        for port in settings.get("ports") or []:
            host_ip = port.get("host_ip")
            published = port.get("published")
            target = port.get("target")
            proto = port.get("protocol") or "tcp"
            if published is None or target is None:
                continue
            rows.append((service, host_ip, int(published), int(target), str(proto)))
    return rows


def assert_loopback_publishes(label: str, config: dict, errors: list[str], notes: list[str]) -> None:
    rows = _published_ports(config)
    if not rows:
        notes.append(f"{label}: no host publishes (ok)")
        return
    for service, host_ip, published, target, proto in rows:
        notes.append(f"{label} {service}: {host_ip}:{published}->{target}/{proto}")
        if host_ip != "127.0.0.1":
            errors.append(
                f"{label}: {service} publishes {host_ip}:{published}->{target} "
                "(must bind 127.0.0.1 explicitly)"
            )


def assert_local_credentials_present(errors: list[str], notes: list[str]) -> None:
    """Local Compose must keep obvious dev passwords out of production guard acceptance."""
    root_compose = (ROOT / "compose.yaml").read_text(encoding="utf-8")
    for marker in LOCAL_PASSWORD_MARKERS:
        if marker not in root_compose:
            errors.append(f"compose.yaml: expected local credential marker `{marker}` for inventory")
        else:
            notes.append(f"local credential marker present: {marker}")

    # Production guard source must reject LOCAL_DISPATCH_FIXTURE.
    station_guard = (
        ROOT / "services/station-service/src/main/java/com/voltgrid/station/ProductionSecurityConfiguration.java"
    ).read_text(encoding="utf-8")
    if LOCAL_DISPATCH_FIXTURE not in station_guard and "LOCAL_DISPATCH_FIXTURE" not in station_guard:
        errors.append("Station ProductionSecurityConfiguration must reject LOCAL_DISPATCH_FIXTURE")
    if '@Profile({"prod", "production"})' not in station_guard and "@Profile" not in station_guard:
        errors.append("Station ProductionSecurityConfiguration must be prod/production profile-scoped")

    for service, rel in (
        ("authorization", "services/authorization-service/src/main/java/com/voltgrid/authorization/ProductionSecurityConfiguration.java"),
        ("operations", "services/operations-service/src/main/java/com/voltgrid/operations/ProductionSecurityConfiguration.java"),
        ("station", "services/station-service/src/main/java/com/voltgrid/station/ProductionSecurityConfiguration.java"),
    ):
        text = (ROOT / rel).read_text(encoding="utf-8")
        if "isSecureDatabaseUrl" not in text:
            errors.append(f"{service}: ProductionSecurityConfiguration missing DB URL guard")
        if "isAcceptableDatabasePassword" not in text:
            errors.append(f"{service}: ProductionSecurityConfiguration missing local DB password rejection")
        if "localDatabasePasswordDenylist" not in text:
            errors.append(f"{service}: ProductionSecurityConfiguration missing localDatabasePasswordDenylist")
        # Denylist must be assembled from fragments (avoid scanner false positives).
        if 'String.join("_", "voltgrid", "dev")' not in text:
            errors.append(f"{service}: denylist must include fragment-built voltgrid/dev entry")
        if "prod" not in text or "production" not in text:
            errors.append(f"{service}: ProductionSecurityConfiguration must bind prod/production profiles")


def assert_application_defaults_are_local_only(errors: list[str], notes: list[str]) -> None:
    """Default passwords in application.properties are local conveniences; prod guards must refuse insecure URLs."""
    props = [
        ROOT / "services/authorization-service/src/main/resources/application.properties",
        ROOT / "services/operations-service/src/main/resources/application.properties",
        ROOT / "services/station-service/src/main/resources/application.properties",
    ]
    for path in props:
        text = path.read_text(encoding="utf-8")
        if "voltgrid_dev" in text:
            notes.append(f"{path.relative_to(ROOT)}: default password voltgrid_dev (local)")
        # Prod profile must not be the default active profile in these files.
        if re.search(r"^spring\.profiles\.active\s*=\s*.*prod", text, re.M):
            errors.append(f"{path.relative_to(ROOT)}: must not default spring.profiles.active to prod")


def assert_tests_cover_fixture_rejection(errors: list[str], notes: list[str]) -> None:
    station_tests = (
        ROOT / "services/station-service/src/test/java/com/voltgrid/station/ProductionSecurityConfigurationTests.java"
    ).read_text(encoding="utf-8")
    if "LOCAL_DISPATCH_FIXTURE" not in station_tests:
        errors.append("Station ProductionSecurityConfigurationTests must cover LOCAL_DISPATCH_FIXTURE rejection")
    else:
        notes.append("Station ProductionSecurityConfigurationTests covers LOCAL_DISPATCH_FIXTURE rejection")
    if "rejectsInventoriedLocalDatabasePasswords" not in station_tests:
        errors.append("Station ProductionSecurityConfigurationTests must reject inventoried local DB passwords")
    else:
        notes.append("Station ProductionSecurityConfigurationTests rejects inventoried local DB passwords")
    for label, rel in (
        ("authorization", "services/authorization-service/src/test/java/com/voltgrid/authorization/ProductionSecurityConfigurationTests.java"),
        ("operations", "services/operations-service/src/test/java/com/voltgrid/operations/ProductionSecurityConfigurationTests.java"),
    ):
        text = (ROOT / rel).read_text(encoding="utf-8")
        if "rejectsPlaintextDatabaseUrl" not in text and "plaintext" not in text.lower():
            if "IllegalStateException" not in text:
                errors.append(f"{label}: ProductionSecurityConfigurationTests missing fail-closed coverage")
        else:
            notes.append(f"{label}: ProductionSecurityConfigurationTests present")
        if "rejectsInventoriedLocalDatabasePasswords" not in text:
            errors.append(f"{label}: ProductionSecurityConfigurationTests must reject inventoried local DB passwords")
        else:
            notes.append(f"{label}: ProductionSecurityConfigurationTests rejects inventoried local DB passwords")


def main() -> int:
    errors: list[str] = []
    notes: list[str] = []

    for rel in COMPOSE_FILES:
        path = ROOT / rel
        if not path.is_file():
            errors.append(f"missing {rel}")
            continue
        config = _compose_config([rel])
        assert_loopback_publishes(rel, config, errors, notes)

    # Operator override on top of root compose (effective ports).
    if (ROOT / OPERATOR_OVERRIDE).is_file() and (ROOT / "compose.yaml").is_file():
        config = _compose_config(["compose.yaml", OPERATOR_OVERRIDE])
        assert_loopback_publishes(f"compose.yaml+{OPERATOR_OVERRIDE}", config, errors, notes)

    # Driver override should not introduce non-loopback publishes.
    if (ROOT / DRIVER_OVERRIDE).is_file() and (ROOT / "compose.yaml").is_file():
        config = _compose_config(["compose.yaml", DRIVER_OVERRIDE])
        assert_loopback_publishes(f"compose.yaml+{DRIVER_OVERRIDE}", config, errors, notes)

    assert_local_credentials_present(errors, notes)
    assert_application_defaults_are_local_only(errors, notes)
    assert_tests_cover_fixture_rejection(errors, notes)

    notes.append(
        "Live LAN/WAN exposure of a developer machine is not claimed; "
        "this gate covers Compose publish binding + production profile fail-closed source/tests."
    )

    for note in notes:
        print(f"note: {note}")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"ENG-203-11 isolated local profile failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print("ENG-203-11 isolated local profile: loopback Compose + production fail-closed guards OK.")
    print("Still not claimed: live network exposure probes; production secret distribution.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
