#!/usr/bin/env python3
"""Build X-REPO-003 module ownership map + dependency graph for audited main."""
from __future__ import annotations

import csv
import hashlib
import json
import re
import subprocess
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[5]
OUT = Path(__file__).resolve().parent
MAIN = "origin/main"

# Module catalog (AGENTS.md ownership table + supporting areas)
MODULES = {
    "services/station-service": {
        "boundary": "Station connectivity, OCPP 2.0.1, transactions, meters, commands, authoritative station state",
        "owner_kind": "service",
    },
    "services/authorization-service": {
        "boundary": "Charging-token authorization and credential lifecycle",
        "owner_kind": "service",
    },
    "services/operations-service": {
        "boundary": "Operational projections, bounded queries, Operations GraphQL",
        "owner_kind": "service",
    },
    "contracts": {
        "boundary": "Shared protocol contracts (proto/gRPC/event schemas)",
        "owner_kind": "contracts",
    },
    "apps/driver-web": {
        "boundary": "Driver web experience (Next.js)",
        "owner_kind": "app",
    },
    "apps/operator-web": {
        "boundary": "Operator web experience (Next.js)",
        "owner_kind": "app",
    },
    "apps/shared-auth": {
        "boundary": "Server-side authentication/session shared library (ADR 0018)",
        "owner_kind": "app",
    },
    "infrastructure": {
        "boundary": "Reproducible infrastructure (compose, terraform, postgresql, local)",
        "owner_kind": "infra",
    },
    "observability": {
        "boundary": "Instrumentation dashboards/alerts/exporters",
        "owner_kind": "infra",
    },
    "integration-tests": {
        "boundary": "Cross-process integration fixtures and verifiers",
        "owner_kind": "tests",
    },
    "tests": {
        "boundary": "Repository infrastructure / workflow / security fixtures",
        "owner_kind": "tests",
    },
    "docs": {
        "boundary": "Programme, ADR, audit and completion documentation",
        "owner_kind": "docs",
    },
    ".github": {
        "boundary": "CI workflows, Actions scripts, PR template, Dependabot",
        "owner_kind": "ci",
    },
    "root": {
        "boundary": "Repository root config, compose, security/readme/agents",
        "owner_kind": "root",
    },
}

# Explicit module-level dependency edges (producer → consumer / uses)
# Semantic map from architecture; not derived from a full AST.
DECLARED_DEPS = [
    # contracts
    ("services/station-service", "contracts", "consumes OCPP/event protobuf contracts"),
    ("services/authorization-service", "contracts", "consumes shared auth/token contracts where published"),
    ("services/operations-service", "contracts", "consumes shared event/query contracts"),
    # station → operations via Kafka outbox
    ("services/operations-service", "services/station-service", "projects station outbox/Kafka events into operational views"),
    ("services/station-service", "services/authorization-service", "authorizes charging tokens via authorization-service"),
    # web apps
    ("apps/driver-web", "apps/shared-auth", "BFF session/OIDC helpers"),
    ("apps/operator-web", "apps/shared-auth", "BFF session/OIDC helpers"),
    ("apps/driver-web", "services/operations-service", "driver GraphQL/API reads (server-side)"),
    ("apps/operator-web", "services/operations-service", "operator GraphQL/API reads/mutations"),
    (
        "apps/driver-web",
        "services/station-service",
        "STATION_GRAPHQL_URL driver start/stop commands (driver-command-api.ts)",
    ),
    (
        "apps/operator-web",
        "services/station-service",
        "STATION_GRAPHQL_URL station registration mutations (station-registration.ts)",
    ),
    ("apps/shared-auth", "infrastructure", "PostgreSQL browser-session store DDL/roles (ADR 0018)"),
    # infra / observability / tests
    ("services/station-service", "infrastructure", "local/compose Postgres/Kafka/TLS fixtures"),
    ("services/operations-service", "infrastructure", "local/compose Postgres/Kafka fixtures"),
    ("services/authorization-service", "infrastructure", "local/compose Postgres fixtures"),
    ("observability", "services/station-service", "scrapes/exports station metrics"),
    ("observability", "services/operations-service", "scrapes/exports operations metrics"),
    ("observability", "services/authorization-service", "scrapes/exports authorization metrics"),
    ("integration-tests", "services/station-service", "cross-process station protocol fixtures"),
    ("integration-tests", "services/operations-service", "cross-process operations fixtures"),
    ("integration-tests", "services/authorization-service", "cross-process authorization fixtures"),
    ("integration-tests", "apps/shared-auth", "browser-session store integration"),
    ("integration-tests", "infrastructure", "compose/network fixtures"),
    ("tests", ".github", "workflow/actionlint/branch-name fixtures"),
    ("tests", "infrastructure", "infra script fixtures"),
    (".github", "apps/driver-web", "CI builds/tests driver-web"),
    (".github", "apps/operator-web", "CI builds/tests operator-web"),
    (".github", "services/station-service", "CI Maven station jobs"),
    (".github", "services/operations-service", "CI Maven operations jobs"),
    (".github", "services/authorization-service", "CI Maven authorization jobs"),
    ("docs", "root", "documents repository policy and product scope"),
]


def run(cmd: list[str]) -> str:
    return subprocess.check_output(cmd, cwd=ROOT, text=True)


def space_oid(oid: str) -> str:
    oid = oid.strip()
    assert re.fullmatch(r"[0-9a-f]{40}", oid), oid
    return " ".join(oid[i : i + 8] for i in range(0, 40, 8))


def assign_module(path: str) -> str:
    if path.startswith("services/station-service/"):
        return "services/station-service"
    if path.startswith("services/authorization-service/"):
        return "services/authorization-service"
    if path.startswith("services/operations-service/"):
        return "services/operations-service"
    if path.startswith("contracts/") or path == "contracts":
        return "contracts"
    if path.startswith("apps/driver-web/"):
        return "apps/driver-web"
    if path.startswith("apps/operator-web/"):
        return "apps/operator-web"
    if path.startswith("apps/shared-auth/"):
        return "apps/shared-auth"
    if path.startswith("infrastructure/"):
        return "infrastructure"
    if path.startswith("observability/"):
        return "observability"
    if path.startswith("integration-tests/"):
        return "integration-tests"
    if path.startswith("tests/"):
        return "tests"
    if path.startswith("docs/"):
        return "docs"
    if path.startswith(".github/"):
        return ".github"
    # root-only tracked files
    if "/" not in path:
        return "root"
    # unexpected top-level directory
    return "UNKNOWN"


def _pom_without_parent(blob: str) -> str:
    """Remove the <parent>...</parent> block so parent artifactIds are not mistaken for the project."""
    return re.sub(r"<parent\b[^>]*>.*?</parent>", "", blob, count=1, flags=re.I | re.S)


def _pom_project_artifact_id(blob: str) -> str | None:
    """Return the project's own artifactId (not parent/plugin/dependency IDs)."""
    body = _pom_without_parent(blob)
    # Project coordinates sit before dependencyManagement / dependencies / build.
    head = re.split(
        r"<(?:dependencyManagement|dependencies|build|profiles|repositories)\b",
        body,
        maxsplit=1,
        flags=re.I,
    )[0]
    m = re.search(r"<artifactId>\s*([^<]+)\s*</artifactId>", head, flags=re.I)
    return m.group(1).strip() if m else None


def _pom_direct_dependency_artifact_ids(blob: str) -> list[str]:
    """ArtifactIds declared under top-level <dependencies>, excluding dependencyManagement."""
    # Drop dependencyManagement so BOM/import coords are not treated as module edges.
    body = re.sub(
        r"<dependencyManagement\b[^>]*>.*?</dependencyManagement>",
        "",
        blob,
        flags=re.I | re.S,
    )
    deps_blocks = re.findall(r"<dependencies\b[^>]*>(.*?)</dependencies>", body, flags=re.I | re.S)
    arts: list[str] = []
    for block in deps_blocks:
        for dep in re.findall(r"<dependency\b[^>]*>(.*?)</dependency>", block, flags=re.I | re.S):
            m = re.search(r"<artifactId>\s*([^<]+)\s*</artifactId>", dep, flags=re.I)
            if m:
                arts.append(m.group(1).strip())
    return arts


def discover_pom_module_refs() -> list[tuple[str, str, str]]:
    """Lightweight scan of Maven module artifact references across service POMs."""
    edges = []
    pom_paths = run(["git", "ls-tree", "-r", "--name-only", MAIN]).splitlines()
    pom_paths = [p for p in pom_paths if p.endswith("pom.xml")]
    artifact_to_module = {}
    for p in pom_paths:
        mod = assign_module(p)
        if mod.startswith("services/") or mod == "contracts":
            blob = run(["git", "show", f"{MAIN}:{p}"])
            art = _pom_project_artifact_id(blob)
            if art:
                artifact_to_module[art] = mod
    for p in pom_paths:
        mod = assign_module(p)
        if not mod.startswith("services/"):
            continue
        blob = run(["git", "show", f"{MAIN}:{p}"])
        for art in _pom_direct_dependency_artifact_ids(blob):
            other = artifact_to_module.get(art)
            if other and other != mod:
                edges.append((mod, other, f"Maven dependency artifactId={art} via {p}"))
    return edges


def discover_package_workspace_refs() -> list[tuple[str, str, str]]:
    edges = []
    for app in ("apps/driver-web", "apps/operator-web"):
        pkg = f"{app}/package.json"
        try:
            blob = run(["git", "show", f"{MAIN}:{pkg}"])
        except subprocess.CalledProcessError:
            continue
        data = json.loads(blob)
        deps = {}
        deps.update(data.get("dependencies") or {})
        deps.update(data.get("devDependencies") or {})
        for name, ver in deps.items():
            if "shared-auth" in name or (isinstance(ver, str) and "shared-auth" in ver):
                edges.append((app, "apps/shared-auth", f"package.json dependency {name}"))
            if isinstance(ver, str) and ver.startswith("workspace:"):
                edges.append((app, "apps/shared-auth", f"workspace dependency {name}"))
        # file: references
        text = blob
        if "shared-auth" in text or "../shared-auth" in text:
            edges.append((app, "apps/shared-auth", "package.json references shared-auth"))
    return edges


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    commit = run(["git", "rev-parse", MAIN]).strip()
    tree = run(["git", "rev-parse", f"{MAIN}^{{tree}}"]).strip()
    ls = run(["git", "ls-tree", "-r", "-l", MAIN]).splitlines()

    rows = []
    path_set = []
    unknowns = []
    for line in ls:
        # format: <mode> <type> <blob> <size>\t<path>
        meta, path = line.split("\t", 1)
        parts = meta.split()
        blob = parts[2]
        size = int(parts[3])
        module = assign_module(path)
        if module == "UNKNOWN":
            unknowns.append(path)
        path_set.append(path)
        rows.append(
            {
                "path": path,
                "blob": space_oid(blob),
                "size": size,
                "module": module,
                "owner_kind": MODULES.get(module, {}).get("owner_kind", "unknown"),
                "boundary": MODULES.get(module, {}).get("boundary", "UNASSIGNED"),
            }
        )

    # Machine validation
    errors = []
    if len(rows) != len(ls):
        errors.append("row count mismatch vs ls-tree")
    if len(path_set) != len(set(path_set)):
        errors.append("duplicate paths")
    if any(not r["module"] for r in rows):
        errors.append("empty module")
    if any(not r["boundary"] for r in rows):
        errors.append("empty boundary")
    if unknowns:
        errors.append(f"unknown modules for paths: {unknowns[:20]}")
    ls_paths = [line.split("\t", 1)[1] for line in ls]
    if path_set != ls_paths:
        errors.append("path order/equality mismatch vs ls-tree")

    # Content hash over path\\0module\\n (ownership assignment identity)
    h = hashlib.sha256()
    for r in rows:
        h.update(f"{r['path']}\0{r['module']}\n".encode())
    ownership_hash = h.hexdigest()

    # Drift vs X-REPO-001 baseline (paths/blobs)
    baseline_csv = ROOT / "docs/audit/current-head/evidence/X-REPO-001/tracked-file-manifest.csv"
    baseline = {}
    with baseline_csv.open(newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            baseline[row["path"]] = row["blob"].replace(" ", "")
    current_blobs = {r["path"]: r["blob"].replace(" ", "") for r in rows}
    added = sorted(set(current_blobs) - set(baseline))
    removed = sorted(set(baseline) - set(current_blobs))
    changed = sorted(p for p in set(current_blobs) & set(baseline) if current_blobs[p] != baseline[p])
    unchanged = len(set(current_blobs) & set(baseline)) - len(changed)

    # Dependency edges
    dep_edges = list(DECLARED_DEPS)
    dep_edges.extend(discover_pom_module_refs())
    dep_edges.extend(discover_package_workspace_refs())
    # de-dupe
    seen = set()
    uniq_deps = []
    for a, b, note in dep_edges:
        key = (a, b, note)
        if key in seen:
            continue
        seen.add(key)
        if a not in MODULES or b not in MODULES:
            errors.append(f"dependency references unknown module: {a} -> {b}")
            continue
        uniq_deps.append({"from_module": a, "to_module": b, "relation": note})

    # Cross-module path violations: none expected for path-prefix ownership; record explicit notes
    violations = []
    # Example heuristic: apps must not contain service Java sources
    for r in rows:
        if r["module"].startswith("apps/") and r["path"].endswith(".java"):
            violations.append({"path": r["path"], "issue": "Java source under apps/ (unexpected)"})
        if r["module"].startswith("services/") and r["path"].startswith("apps/"):
            violations.append({"path": r["path"], "issue": "path/module contradiction"})

    # Write ownership CSV
    own_path = OUT / "module-ownership.csv"
    with own_path.open("w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(
            f,
            fieldnames=["path", "blob", "size", "module", "owner_kind", "boundary"],
            lineterminator="\n",
        )
        w.writeheader()
        w.writerows(rows)

    counts = Counter(r["module"] for r in rows)
    with (OUT / "module-counts.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f, lineterminator="\n")
        w.writerow(["module", "owner_kind", "file_count", "boundary"])
        for mod, n in sorted(counts.items(), key=lambda kv: (-kv[1], kv[0])):
            meta = MODULES[mod]
            w.writerow([mod, meta["owner_kind"], n, meta["boundary"]])

    with (OUT / "module-dependencies.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=["from_module", "to_module", "relation"], lineterminator="\n")
        w.writeheader()
        w.writerows(uniq_deps)

    with (OUT / "drift-vs-x-repo-001.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f, lineterminator="\n")
        w.writerow(["change", "path"])
        for p in added:
            w.writerow(["added", p])
        for p in removed:
            w.writerow(["removed", p])
        for p in changed:
            w.writerow(["blob_changed", p])

    with (OUT / "cross-module-violations.csv").open("w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=["path", "issue"], lineterminator="\n")
        w.writeheader()
        w.writerows(violations)

    summary = {
        "audited_main": commit,
        "audited_tree": tree,
        "tracked_files": len(rows),
        "ownership_sha256": ownership_hash,
        "module_count": len(counts),
        "dependency_edges": len(uniq_deps),
        "unknown_paths": unknowns,
        "violations": len(violations),
        "drift": {
            "baseline_files": len(baseline),
            "unchanged_blob": unchanged,
            "blob_changed": len(changed),
            "added": len(added),
            "removed": len(removed),
        },
        "validation_errors": errors,
    }
    (OUT / "validation-summary.json").write_text(json.dumps(summary, indent=2) + "\n")

    print(json.dumps(summary, indent=2))
    if errors:
        raise SystemExit("validation failed")


if __name__ == "__main__":
    main()
