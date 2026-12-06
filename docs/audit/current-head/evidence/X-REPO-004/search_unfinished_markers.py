#!/usr/bin/env python3
"""X-REPO-004 unfinished-marker register for audited main."""
from __future__ import annotations

import csv
import hashlib
import json
import re
import subprocess
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[5]
OUT = Path(__file__).resolve().parent
MAIN = "origin/main"

# Deterministic search expressions (documented in evidence)
PATTERNS = [
    ("TODO_FIXME_XXX_HACK", re.compile(r"\b(TODO|FIXME|XXX|HACK)\b", re.I)),
    ("UnsupportedOperationException", re.compile(r"UnsupportedOperationException")),
    ("NotImplemented", re.compile(r"\bNotImplemented(?:Error|Exception)?\b|\bnotImplemented\b")),
    ("placeholder", re.compile(r"\bplaceholder\b", re.I)),
    ("no_op_noop", re.compile(r"\bno-?op\b|\bno_op\b|\bnoop\b", re.I)),
    ("LocalCapture", re.compile(r"LocalCapture")),
    ("mock_demo_stub", re.compile(r"\b(mock|demo|stub)\b", re.I)),
]

# Skip binary-ish extensions for content search
BINARY_EXT = {
    ".png",
    ".jpg",
    ".jpeg",
    ".gif",
    ".webp",
    ".ico",
    ".woff",
    ".woff2",
    ".ttf",
    ".otf",
    ".pdf",
    ".jar",
    ".zip",
    ".gz",
}


def run(cmd: list[str]) -> str:
    return subprocess.check_output(cmd, cwd=ROOT, text=True)


def classify(path: str, pattern_id: str, line: str) -> tuple[str, str]:
    """Return (disposition, note). Heuristic with path context; not automatic bugs."""
    lower = path.lower()
    text = line.strip()
    text_l = text.lower()

    # Test fixtures / test code
    if (
        "/test/" in lower
        or "/tests/" in lower
        or lower.startswith("tests/")
        or lower.startswith("integration-tests/")
        or lower.endswith(".test.ts")
        or lower.endswith(".test.tsx")
        or lower.endswith(".spec.ts")
        or lower.endswith(".spec.tsx")
        or "testcontainers" in lower
        or "/__tests__/" in lower
        or lower.endswith("tests.java")
        or "IT.java" in path
        or path.endswith("Test.java")
        or path.endswith("Tests.java")
        or "/e2e/" in lower
    ):
        if pattern_id in {"mock_demo_stub", "LocalCapture", "placeholder", "no_op_noop"}:
            return "test_fixture", "Hit inside test/fixture/e2e path"
        return "test_fixture", "Marker inside test path"

    # Docs / audit / programme / any README historical text (before exception heuristics)
    if lower.startswith("docs/") or path in {"README.md", "SECURITY.md", "AGENTS.md"} or path.endswith(
        "/README.md"
    ):
        return "historical_obsolete", "Documentation/README mention; not production executable gap"

    # UI form placeholders (React/HTML attribute) — intentional UX copy, not unfinished work
    if pattern_id == "placeholder" and (
        re.search(r"\bplaceholder\s*=", text, re.I)
        or "placeholder:" in text_l
        or "loading placeholder" in text_l
        or "never replaced by placeholder" in text_l
    ):
        return "intentional_disabled", "UI placeholder attribute/style/copy"

    # gRPC stub imports/types are framework APIs, not mock adapters
    if pattern_id == "mock_demo_stub" and re.search(
        r"\bio\.grpc\.stub\b|\bStreamObserver\b|BlockingStub|\.stub\b|\bstub\.",
        text,
    ):
        return "intentional_disabled", "gRPC stub API import/type/field; not a mock adapter"

    # OCPP protocol NotImplemented CALLERROR code string
    if pattern_id == "NotImplemented" and (
        '"NotImplemented"' in text or "'NotImplemented'" in text or "CALLERROR" in text
    ):
        return "intentional_disabled", "OCPP protocol NotImplemented CALLERROR response"

    # Explicit pending placeholder comments (fail-closed totals)
    if pattern_id == "placeholder" and "pending placeholder" in text_l:
        return "intentional_disabled", "Fail-closed pending placeholder; no fabricated totals"

    # LocalCapture* production adapter — intentional non-live capture sink
    if "LocalCapture" in path or "LocalCapture" in text:
        if pattern_id in {"LocalCapture", "no_op_noop", "mock_demo_stub"}:
            return "intentional_disabled", "LocalCapture adapter / non-live sink (fail-closed for live delivery)"

    # Operator console copy about demo mode
    if pattern_id == "mock_demo_stub" and "demo mode" in text_l:
        return "intentional_disabled", "UI/copy gating local demo mode; not a production mock"

    # Terraform plan-only mock provider scripts
    if pattern_id == "mock_demo_stub" and "terraform" in lower and "mock-provider" in text_l:
        return "intentional_disabled", "Plan-only terraform mock-provider verification script"

    # Intentional fail-closed / disabled adapters (code only)
    if pattern_id in {"UnsupportedOperationException", "NotImplemented", "no_op_noop"}:
        if any(
            k in text_l
            for k in (
                "fail closed",
                "fail-closed",
                "disabled",
                "not supported",
                "intentionally",
                "activation",
                "not implemented",
                "live capture",
                "live delivery",
                "live application",
                "live module",
                "grid export",
                "dynamic dispatch",
                "payout not",
                "inference not",
                "battery swap",
                "automated shutdown",
            )
        ):
            return "intentional_disabled", "Exception/no-op used as intentional fail-closed/disabled path"
        if (
            "/adapter/" in lower
            or "Fake" in path
            or "NoOp" in path
            or re.search(r"\bNoOp\b", text)
            or re.search(r"\bno-?op\b", text_l)
        ):
            return "intentional_disabled", "Adapter/no-op style path"

    # Workflows / scripts mentioning mocks
    if lower.startswith(".github/") and pattern_id == "mock_demo_stub":
        return "intentional_disabled", "CI workflow reference"

    # Local demo runbooks at repo root / apps
    if pattern_id == "mock_demo_stub" and (
        "demo" in lower or "local-demo" in lower or path.endswith("README.md")
    ):
        return "historical_obsolete", "Demo/runbook documentation reference"

    # Production source default
    if pattern_id == "TODO_FIXME_XXX_HACK":
        return "active_gap", "TODO/FIXME-style marker in non-test source/config"
    if pattern_id in {"UnsupportedOperationException", "NotImplemented"}:
        return "unresolved", "Exception marker needs call-site review; not auto-classified as gap"
    if pattern_id == "LocalCapture":
        return "unresolved", "LocalCapture outside tests — review call site"
    if pattern_id == "placeholder":
        return "unresolved", "Placeholder token; verify whether production or copy"
    if pattern_id == "no_op_noop":
        return "unresolved", "No-op naming; verify intentional adapter vs gap"
    if pattern_id == "mock_demo_stub":
        return "unresolved", "Mock/demo/stub token outside tests; verify isolation"

    return "unresolved", "Unclassified"


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    commit = run(["git", "rev-parse", MAIN]).strip()
    tree = run(["git", "rev-parse", f"{MAIN}^{{tree}}"]).strip()
    paths = run(["git", "ls-tree", "-r", "--name-only", MAIN]).splitlines()

    hits = []
    excluded_binary = []
    scanned = 0
    for path in paths:
        ext = Path(path).suffix.lower()
        if ext in BINARY_EXT:
            excluded_binary.append(path)
            continue
        try:
            content = run(["git", "show", f"{MAIN}:{path}"])
        except subprocess.CalledProcessError:
            continue
        scanned += 1
        # Skip obvious lockfiles for mock keyword noise? still search but classify
        for i, line in enumerate(content.splitlines(), 1):
            for pid, cre in PATTERNS:
                if cre.search(line):
                    disp, note = classify(path, pid, line)
                    hits.append(
                        {
                            "path": path,
                            "line": i,
                            "pattern_id": pid,
                            "disposition": disp,
                            "snippet": line.strip()[:240],
                            "note": note,
                        }
                    )

    # Machine checks
    errors = []
    if any(h["line"] < 1 for h in hits):
        errors.append("invalid line numbers")
    paths_hit = [h["path"] for h in hits]
    if any(p not in paths for p in paths_hit):
        errors.append("hit path not in tracked set")

    counts = Counter(h["disposition"] for h in hits)
    pattern_counts = Counter(h["pattern_id"] for h in hits)

    # Content hash over stable hit identity
    h = hashlib.sha256()
    for row in sorted(hits, key=lambda r: (r["path"], r["line"], r["pattern_id"])):
        h.update(f"{row['path']}:{row['line']}:{row['pattern_id']}:{row['disposition']}\n".encode())

    with (OUT / "unfinished-markers.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(
            f,
            fieldnames=["path", "line", "pattern_id", "disposition", "snippet", "note"],
        )
        w.writeheader()
        w.writerows(sorted(hits, key=lambda r: (r["path"], r["line"], r["pattern_id"])))

    with (OUT / "disposition-summary.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["disposition", "count"])
        for k, v in sorted(counts.items()):
            w.writerow([k, v])

    with (OUT / "pattern-summary.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["pattern_id", "count"])
        for k, v in sorted(pattern_counts.items()):
            w.writerow([k, v])

    # Active gaps list for human follow-up (link existing issues where known — none auto-created)
    active = [h for h in hits if h["disposition"] == "active_gap"]
    with (OUT / "active-gaps.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(
            f,
            fieldnames=["path", "line", "pattern_id", "snippet", "note", "linked_issue"],
        )
        w.writeheader()
        for row in sorted(active, key=lambda r: (r["path"], r["line"])):
            w.writerow(
                {
                    "path": row["path"],
                    "line": row["line"],
                    "pattern_id": row["pattern_id"],
                    "snippet": row["snippet"],
                    "note": row["note"],
                    "linked_issue": "",
                }
            )

    summary = {
        "audited_main": commit,
        "audited_tree": tree,
        "tracked_paths": len(paths),
        "scanned_text_paths": scanned,
        "excluded_binary_paths": len(excluded_binary),
        "hit_count": len(hits),
        "disposition_counts": dict(counts),
        "pattern_counts": dict(pattern_counts),
        "register_sha256": h.hexdigest(),
        "search_patterns": [p[0] for p in PATTERNS],
        "binary_extensions_excluded": sorted(BINARY_EXT),
        "validation_errors": errors,
        "active_gap_count": len(active),
    }
    (OUT / "validation-summary.json").write_text(json.dumps(summary, indent=2) + "\n")
    print(json.dumps(summary, indent=2))
    if errors:
        raise SystemExit("validation failed")


if __name__ == "__main__":
    main()
