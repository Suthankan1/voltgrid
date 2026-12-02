"""Mac gate: VG-207 voltgrid Micrometer labels stay low-cardinality.

Fails when main sources tag voltgrid.* meters with unbounded identifiers
(station/token/transaction/message/user/org). Does **not** scrape Prometheus
or claim measured SLOs under production load (VG-209).
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

ALLOWED_TAG_KEYS = {"status", "reason"}
FORBIDDEN_TAG_KEYS = {
    "station",
    "stationid",
    "station_id",
    "token",
    "rfid",
    "idtoken",
    "id_token",
    "transaction",
    "transactionid",
    "transaction_id",
    "messageid",
    "message_id",
    "organization",
    "organizationid",
    "organization_id",
    "userid",
    "user_id",
    "actor",
    "actorid",
    "connector",
    "evse",
}

# meterRegistry.counter("voltgrid.foo", "key", "value", ...)
COUNTER_CALL_RE = re.compile(
    r'meterRegistry\.(?:counter|timer|gauge)\(\s*"voltgrid\.[^"]+"(?P<args>[^;]*)\)',
    re.S,
)
# .tag("key", ...) or Tags.of("key", ...)
TAG_KEY_RE = re.compile(r'(?:\.tag|Tags\.of)\(\s*"([^"]+)"')


def collect_main_java(root: Path) -> list[tuple[Path, str]]:
    files: list[tuple[Path, str]] = []
    for service in ("authorization-service", "operations-service", "station-service"):
        main = root / "services" / service / "src" / "main"
        if not main.is_dir():
            continue
        for path in main.rglob("*.java"):
            files.append((path, path.read_text(encoding="utf-8")))
    return files


def check_counter_args(rel: str, args: str, errors: list[str]) -> None:
    # args after meter name: , "k", "v", "k2", "v2"
    parts = re.findall(r'"([^"]+)"', args)
    # parts are alternating key,value for counter(name, k, v, ...)
    keys = parts[0::2]
    for key in keys:
        lowered = key.lower()
        if lowered in FORBIDDEN_TAG_KEYS:
            errors.append(f"{rel}: forbidden high-cardinality tag key `{key}` on voltgrid meter")
        elif lowered not in ALLOWED_TAG_KEYS:
            # Unknown keys are treated as residual risk — fail closed for new labels.
            errors.append(
                f"{rel}: unexpected voltgrid meter tag key `{key}` "
                f"(allowed: {sorted(ALLOWED_TAG_KEYS)})"
            )


def main() -> int:
    root = Path(__file__).resolve().parents[2]
    errors: list[str] = []
    meter_sites = 0

    for path, text in collect_main_java(root):
        rel = path.as_posix()
        for match in COUNTER_CALL_RE.finditer(text):
            meter_sites += 1
            check_counter_args(rel, match.group("args"), errors)
        for match in TAG_KEY_RE.finditer(text):
            # Only flag when near a voltgrid meter registration in the same file.
            if "voltgrid." not in text:
                continue
            key = match.group(1)
            lowered = key.lower()
            if lowered in FORBIDDEN_TAG_KEYS:
                errors.append(f"{rel}: forbidden tag helper key `{key}` with voltgrid meters present")

    if meter_sites == 0:
        errors.append("no voltgrid meterRegistry.counter/timer/gauge sites found")

    if errors:
        for err in errors:
            print(f"::error::{err}", file=sys.stderr)
        print(f"Metric cardinality label gate failed ({len(errors)} issue(s)).", file=sys.stderr)
        return 1

    print(
        f"Metric cardinality label checks passed "
        f"({meter_sites} voltgrid meter call site(s); allowed keys={sorted(ALLOWED_TAG_KEYS)})."
    )
    print("Still not claimed: measured field SLOs / 5k-station load (VG-209).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
