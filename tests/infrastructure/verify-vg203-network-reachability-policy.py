"""ENG-203-08 / VG-203: enumerate exposed ports and prove internal-only posture.

Static contract over checked-in Compose publishes and Terraform security groups.
Does not claim live AWS reachability probes or Terraform apply.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

import yaml

TF_ENV = Path("infrastructure/terraform/environments/dev")

# Exhaustive allowlist: every aws_vpc_security_group_ingress_rule in the env
# must match exactly one of these tuples (name → destination SG, source, ports).
ALLOWED_INGRESS: dict[str, dict[str, object]] = {
    "alb_https": {
        "dest_sg": "alb",
        "source": ("cidr", "0.0.0.0/0"),
        "from_port": 443,
        "to_port": 443,
        "ip_protocol": "tcp",
    },
    "station_from_alb": {
        "dest_sg": "station",
        "source": ("sg", "alb"),
        "from_port": 8080,
        "to_port": 8080,
        "ip_protocol": "tcp",
    },
    "operations_from_alb": {
        "dest_sg": "operations",
        "source": ("sg", "alb"),
        "from_port": 8081,
        "to_port": 8081,
        "ip_protocol": "tcp",
    },
    "authorization_from_station": {
        "dest_sg": "authorization",
        "source": ("sg", "station"),
        "from_port": 9090,
        "to_port": 9090,
        "ip_protocol": "tcp",
    },
    "station_to_station_db": {
        "dest_sg": "station_db",
        "source": ("sg", "station"),
        "from_port": 5432,
        "to_port": 5432,
        "ip_protocol": "tcp",
    },
    "authorization_to_authorization_db": {
        "dest_sg": "authorization_db",
        "source": ("sg", "authorization"),
        "from_port": 5432,
        "to_port": 5432,
        "ip_protocol": "tcp",
    },
    "operations_to_operations_db": {
        "dest_sg": "operations_db",
        "source": ("sg", "operations"),
        "from_port": 5432,
        "to_port": 5432,
        "ip_protocol": "tcp",
    },
}

COMPOSE_FILES = (
    "compose.yaml",
    "observability/local/compose.yaml",
    "infrastructure/local/postgres/compose.yaml",
)

RESOURCE_INGRESS_RE = re.compile(
    r'resource\s+"aws_vpc_security_group_ingress_rule"\s+"(?P<name>[^"]+)"\s*\{(?P<body>.*?)\n\}',
    re.S,
)
# Alternate ingress forms are unsupported by the allowlist and must be rejected.
LEGACY_SG_RULE_RE = re.compile(
    r'resource\s+"aws_security_group_rule"\s+"(?P<name>[^"]+)"\s*\{(?P<body>.*?)\n\}',
    re.S,
)
AWS_SECURITY_GROUP_RE = re.compile(
    r'resource\s+"aws_security_group"\s+"(?P<name>[^"]+)"\s*\{(?P<body>.*?)\n\}',
    re.S,
)
INLINE_INGRESS_RE = re.compile(r"(?m)^\s*ingress\s*\{")
LISTENER_RE = re.compile(
    r'resource\s+"aws_lb_listener"\s+"(?P<name>[^"]+)"\s*\{(?P<body>.*?)\n\}',
    re.S,
)

# Short-form publish: [HOST:]HOST_PORT:CONTAINER_PORT[/PROTO]
_SHORT_PUBLISH_RE = re.compile(
    r"^(?:(?P<host>[^:]+):)?(?P<published>\d+):(?P<target>\d+)(?:/(?P<proto>[a-zA-Z0-9]+))?$"
)


def _attr(body: str, key: str) -> str | None:
    match = re.search(rf"(?m)^\s*{re.escape(key)}\s*=\s*(.+?)\s*$", body)
    if not match:
        return None
    return match.group(1).strip().strip('"')


def _collect_ingress(root: Path) -> dict[str, tuple[Path, str]]:
    """Discover every ingress rule across all .tf files in the env."""
    found: dict[str, tuple[Path, str]] = {}
    env_dir = root / TF_ENV
    for path in sorted(env_dir.rglob("*.tf")):
        text = path.read_text(encoding="utf-8")
        for match in RESOURCE_INGRESS_RE.finditer(text):
            name = match.group("name")
            if name in found:
                raise SystemExit(f"duplicate ingress resource name {name!r}")
            found[name] = (path, match.group("body"))
    return found


def _reject_alternate_ingress_forms(root: Path, errors: list[str]) -> None:
    """Fail closed on aws_security_group_rule / inline SG ingress (not allowlisted)."""
    env_dir = root / TF_ENV
    for path in sorted(env_dir.rglob("*.tf")):
        text = path.read_text(encoding="utf-8")
        rel = path.relative_to(root)
        for match in LEGACY_SG_RULE_RE.finditer(text):
            body = match.group("body")
            rule_type = (_attr(body, "type") or "").strip().strip('"')
            if rule_type == "ingress" or rule_type == "":
                # Empty type is invalid HCL in practice; still reject the resource form.
                errors.append(
                    f"{rel}: unsupported aws_security_group_rule "
                    f"{match.group('name')!r} (use aws_vpc_security_group_ingress_rule "
                    "and the exhaustive allowlist)"
                )
        for match in AWS_SECURITY_GROUP_RE.finditer(text):
            if INLINE_INGRESS_RE.search(match.group("body")):
                errors.append(
                    f"{rel}: unsupported inline ingress block on aws_security_group "
                    f"{match.group('name')!r} (use aws_vpc_security_group_ingress_rule "
                    "and the exhaustive allowlist)"
                )


def _normalize_publish(
    entry: object, *, rel: str, service: str, errors: list[str]
) -> tuple[str, int, int, str] | None:
    """Normalize a Compose ports entry; fail closed on omitted/non-loopback hosts."""
    label = f"{rel}:{service}"
    if isinstance(entry, str):
        match = _SHORT_PUBLISH_RE.fullmatch(entry.strip())
        if not match:
            errors.append(f"{label}: unsupported publish syntax {entry!r}")
            return None
        host = match.group("host")
        if host is None:
            errors.append(
                f"{label}: publish {entry!r} omits host address "
                "(must bind 127.0.0.1 explicitly)"
            )
            return None
        return (
            host,
            int(match.group("published")),
            int(match.group("target")),
            (match.group("proto") or "tcp").lower(),
        )

    if isinstance(entry, dict):
        host = entry.get("host_ip") or entry.get("published_ip")
        published = entry.get("published")
        target = entry.get("target")
        proto = str(entry.get("protocol") or "tcp").lower()
        if host is None:
            errors.append(
                f"{label}: long-form publish missing host_ip "
                f"(must bind 127.0.0.1 explicitly): {entry!r}"
            )
            return None
        if published is None or target is None:
            errors.append(f"{label}: long-form publish missing published/target: {entry!r}")
            return None
        return (str(host), int(published), int(target), proto)

    errors.append(f"{label}: unsupported publish entry type {type(entry).__name__}: {entry!r}")
    return None


def _compose_published(
    root: Path, rel: str, errors: list[str]
) -> list[tuple[str, str, int, int, str]]:
    """Parse Compose publishes via YAML (fail closed on non-loopback / odd syntax)."""
    data = yaml.safe_load((root / rel).read_text(encoding="utf-8")) or {}
    services = data.get("services") or {}
    published: list[tuple[str, str, int, int, str]] = []
    for service, cfg in services.items():
        if not isinstance(cfg, dict):
            continue
        network_mode = cfg.get("network_mode")
        if isinstance(network_mode, str) and network_mode.strip().lower() == "host":
            errors.append(
                f"{rel}:{service}: network_mode=host is forbidden "
                "(bypasses loopback publish isolation)"
            )
            continue
        ports = cfg.get("ports") or []
        if ports is None:
            continue
        if not isinstance(ports, list):
            errors.append(f"{rel}:{service}: ports must be a list, got {type(ports).__name__}")
            continue
        for entry in ports:
            normalized = _normalize_publish(entry, rel=rel, service=service, errors=errors)
            if normalized is None:
                continue
            host, published_port, target, proto = normalized
            published.append((service, host, published_port, target, proto))
    return published


def _validate_ingress_rule(name: str, body: str, expect: dict[str, object], errors: list[str]) -> str:
    dest = _attr(body, "security_group_id") or ""
    expected_dest = f"aws_security_group.{expect['dest_sg']}.id"
    if expected_dest not in dest:
        errors.append(f"{name}: destination SG must be {expected_dest}, got {dest}")

    protocol = (_attr(body, "ip_protocol") or "").lower()
    if protocol != expect["ip_protocol"]:
        errors.append(f"{name}: ip_protocol must be {expect['ip_protocol']!r}, got {protocol!r}")

    from_port = int(_attr(body, "from_port") or "-1")
    to_port = int(_attr(body, "to_port") or "-1")
    if from_port != expect["from_port"] or to_port != expect["to_port"]:
        errors.append(
            f"{name}: expected ports {expect['from_port']}-{expect['to_port']}, "
            f"got {from_port}-{to_port}"
        )

    source_kind, source_value = expect["source"]  # type: ignore[misc]
    cidr = _attr(body, "cidr_ipv4")
    peer = _attr(body, "referenced_security_group_id")
    ipv6 = _attr(body, "cidr_ipv6")
    prefix = _attr(body, "prefix_list_id")

    if source_kind == "cidr":
        if cidr != source_value:
            errors.append(f"{name}: expected cidr_ipv4 {source_value!r}, got {cidr!r}")
        if peer or ipv6 or prefix:
            errors.append(f"{name}: public CIDR rule must not set SG/IPv6/prefix sources")
        inventory_line = f"ingress {name}: {expect['dest_sg']} tcp/{from_port} from {cidr}"
    else:
        expected_peer = f"aws_security_group.{source_value}.id"
        if not peer or expected_peer not in peer:
            errors.append(f"{name}: expected peer {expected_peer}, got {peer!r}")
        if cidr or ipv6 or prefix:
            errors.append(f"{name}: SG-peer rule must not set CIDR/IPv6/prefix sources")
        inventory_line = (
            f"ingress {name}: {expect['dest_sg']} tcp/{from_port} from sg:{source_value}"
        )

    return inventory_line


def _self_check_mutations() -> None:
    """Negative regression: unexpected / retargeted rules must fail allowlist logic."""
    errors: list[str] = []
    # Extra rule name not in allowlist would be caught by set difference in main;
    # here assert destination mismatch is detected.
    body = (
        '  security_group_id = aws_security_group.authorization.id\n'
        '  referenced_security_group_id = aws_security_group.alb.id\n'
        "  from_port = 8080\n"
        "  to_port = 8080\n"
        '  ip_protocol = "tcp"\n'
    )
    _validate_ingress_rule("station_from_alb", body, ALLOWED_INGRESS["station_from_alb"], errors)
    if not any("destination SG" in e for e in errors):
        raise SystemExit("self-check failed: retargeted destination SG not detected")

    errors2: list[str] = []
    body2 = (
        '  security_group_id = aws_security_group.alb.id\n'
        '  cidr_ipv4 = "203.0.113.0/24"\n'
        "  from_port = 443\n"
        "  to_port = 443\n"
        '  ip_protocol = "tcp"\n'
    )
    _validate_ingress_rule("alb_https", body2, ALLOWED_INGRESS["alb_https"], errors2)
    if not any("cidr_ipv4" in e for e in errors2):
        raise SystemExit("self-check failed: non-world CIDR not detected")

    omit_errors: list[str] = []
    if _normalize_publish("9090:9090", rel="t", service="svc", errors=omit_errors) is not None:
        raise SystemExit("self-check failed: omitted-host publish accepted")
    if not any("omits host" in e for e in omit_errors):
        raise SystemExit("self-check failed: omitted-host publish not reported")

    wild_errors: list[str] = []
    normalized = _normalize_publish(
        "0.0.0.0:9090:9090", rel="t", service="svc", errors=wild_errors
    )
    if normalized is None or normalized[0] != "0.0.0.0":
        raise SystemExit("self-check failed: wildcard host not parsed for rejection")

    alt_errors: list[str] = []
    sample = (
        'resource "aws_security_group_rule" "extra" {\n'
        '  type = "ingress"\n'
        "  from_port = 8080\n"
        "  to_port = 8080\n"
        '  protocol = "tcp"\n'
        '  cidr_blocks = ["203.0.113.0/24"]\n'
        "  security_group_id = aws_security_group.station.id\n"
        "}\n"
        'resource "aws_security_group" "station" {\n'
        "  ingress {\n"
        "    from_port = 8080\n"
        "    to_port = 8080\n"
        '    protocol = "tcp"\n'
        '    cidr_blocks = ["0.0.0.0/0"]\n'
        "  }\n"
        "}\n"
    )
    tmp_root = Path("/tmp/eng-203-08-alt-ingress-self-check")
    tf_dir = tmp_root / TF_ENV
    tf_dir.mkdir(parents=True, exist_ok=True)
    (tf_dir / "extra.tf").write_text(sample, encoding="utf-8")
    _reject_alternate_ingress_forms(tmp_root, alt_errors)
    if not any("aws_security_group_rule" in e for e in alt_errors):
        raise SystemExit("self-check failed: aws_security_group_rule not rejected")
    if not any("inline ingress" in e for e in alt_errors):
        raise SystemExit("self-check failed: inline ingress block not rejected")

    host_net_errors: list[str] = []
    host_net_root = Path("/tmp/eng-203-08-host-net-self-check")
    host_net_root.mkdir(parents=True, exist_ok=True)
    host_compose = host_net_root / "compose-host.yaml"
    host_compose.write_text(
        "services:\n  kafka:\n    network_mode: host\n",
        encoding="utf-8",
    )
    _compose_published(host_net_root, "compose-host.yaml", host_net_errors)
    if not any("network_mode=host" in e for e in host_net_errors):
        raise SystemExit("self-check failed: network_mode=host not rejected")


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    errors: list[str] = []
    inventory: list[str] = []

    _self_check_mutations()
    _reject_alternate_ingress_forms(root, errors)

    ingress_by_name = _collect_ingress(root)
    discovered = set(ingress_by_name)
    allowed = set(ALLOWED_INGRESS)

    unexpected = sorted(discovered - allowed)
    missing = sorted(allowed - discovered)
    for name in unexpected:
        path, _ = ingress_by_name[name]
        errors.append(
            f"unexpected ingress rule {name!r} in {path.relative_to(root)} "
            "(not in exhaustive allowlist)"
        )
    for name in missing:
        errors.append(f"missing required ingress rule {name!r}")

    for name in sorted(allowed & discovered):
        _, body = ingress_by_name[name]
        inventory.append(
            _validate_ingress_rule(name, body, ALLOWED_INGRESS[name], errors)
        )

    load_balancer = (root / TF_ENV / "load-balancer.tf").read_text(encoding="utf-8")
    for match in LISTENER_RE.finditer(load_balancer):
        body = match.group("body")
        port = _attr(body, "port")
        protocol = (_attr(body, "protocol") or "").upper()
        inventory.append(f"alb-listener {match.group('name')}: {protocol}:{port}")
        if port == "80" or protocol == "HTTP":
            errors.append(
                f"unexpected plaintext ALB listener {match.group('name')} "
                f"({protocol}:{port}); current posture is HTTPS:443 only"
            )
    if 'resource "aws_lb_listener" "https"' not in load_balancer:
        errors.append("missing aws_lb_listener.https")
    if not any(
        _attr(m.group("body"), "port") == "443" for m in LISTENER_RE.finditer(load_balancer)
    ):
        errors.append("HTTPS listener must bind port 443")

    station_service = (root / TF_ENV / "station-service.tf").read_text(encoding="utf-8")
    authorization_service = (root / TF_ENV / "authorization-service.tf").read_text(
        encoding="utf-8"
    )
    operations_service = (root / TF_ENV / "operations-service.tf").read_text(encoding="utf-8")
    if "assign_public_ip = false" not in authorization_service:
        errors.append("authorization-service.tf: assign_public_ip must be false")
    if "assign_public_ip = false" not in operations_service:
        errors.append("operations-service.tf: assign_public_ip must be false")
    if "assign_public_ip = true" in station_service:
        inventory.append(
            "note: station-service assign_public_ip=true; ingress still ALB-SG-only "
            "(live ENI probe OPEN / not claimed)"
        )

    database_tf = (root / TF_ENV / "database.tf").read_text(encoding="utf-8")
    if "publicly_accessible = false" not in database_tf:
        errors.append("database.tf: publicly_accessible must be false")
    inventory.append("rds publicly_accessible=false")

    for rel in COMPOSE_FILES:
        published = _compose_published(root, rel, errors)
        if not published and rel == "compose.yaml":
            errors.append(f"{rel}: expected host publishes for station/ops/authz")
        for service, host_ip, published_port, target, proto in published:
            inventory.append(
                f"compose {rel} {service}: {host_ip}:{published_port}->{target}/{proto}"
            )
            if host_ip != "127.0.0.1":
                errors.append(
                    f"{rel}:{service} publishes on {host_ip!r}:{published_port} "
                    "(must be 127.0.0.1)"
                )

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(
            f"VG-203 network reachability policy failed ({len(errors)} issue(s)).",
            file=sys.stderr,
        )
        return 1

    print("Exposed-port inventory (static):")
    for line in inventory:
        print(f"  - {line}")
    print(
        f"Exhaustive ingress allowlist ({len(ALLOWED_INGRESS)} rules) + loopback Compose "
        "publishes verified; no unauthorized ingress beyond the allowlist."
    )
    print("Still not claimed: live VPC probes, AWS apply, production ENI scanning.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
