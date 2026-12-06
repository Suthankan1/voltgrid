# X-REPO-003 — Module ownership map

**Task:** X-REPO-003 / [#568](https://github.com/Suthankan1/voltgrid/issues/568)
**Observation UTC:** 2026-12-06T05:05:00Z
**Audited main:** `92ae26d3e81b3fb4468ea0365a5b9d1817d961e6`
**Audited main tree:** `1f00bdd8bbb92e33c65d353d8264f1a7d21017aa`
**Ownership assignment SHA-256:** `d6bbd714b8dfc26f54f1c8bf3315d76ef2f0916aca6cfa0797655b5555f77cad` (SHA-256 over sorted `path\0module\n`)
**Tracked files:** 2936
**Modules:** 14
**Ledger CSV:** [X-REPO-003/module-ownership.csv](X-REPO-003/module-ownership.csv)
**Module counts:** [X-REPO-003/module-counts.csv](X-REPO-003/module-counts.csv)
**Dependencies:** [X-REPO-003/module-dependencies.csv](X-REPO-003/module-dependencies.csv) (31 edges)
**Drift vs X-REPO-001:** [X-REPO-003/drift-vs-x-repo-001.csv](X-REPO-003/drift-vs-x-repo-001.csv)

## Acceptance

| Criterion | Result |
| --- | --- |
| Every file has a responsible module | **PASS** — 2936/2936 paths assigned; 0 UNKNOWN; machine path-equality vs `git ls-tree -r origin/main` |
| Dependency map | **PASS** — 31 module-level edges (architecture + Maven/package refs); see CSV |
| No silent omissions / duplicates | **PASS** — unique paths; validation-summary errors empty |
| Deep line review claim | **NOT CLAIMED** — ownership is path-prefix + AGENTS.md boundary mapping |

## Module counts

| Module | Kind | Files | Boundary |
| --- | --- | ---: | --- |
| `services/station-service` | service | 1083 | Station connectivity, OCPP 2.0.1, transactions, meters, commands, authoritative station state |
| `docs` | docs | 742 | Programme, ADR, audit and completion documentation |
| `apps/operator-web` | app | 489 | Operator web experience (Next.js) |
| `services/operations-service` | service | 255 | Operational projections, bounded queries, Operations GraphQL |
| `apps/driver-web` | app | 129 | Driver web experience (Next.js) |
| `tests` | tests | 84 | Repository infrastructure / workflow / security fixtures |
| `services/authorization-service` | service | 63 | Charging-token authorization and credential lifecycle |
| `infrastructure` | infra | 29 | Reproducible infrastructure (compose, terraform, postgresql, local) |
| `integration-tests` | tests | 25 | Cross-process integration fixtures and verifiers |
| `.github` | ci | 18 | CI workflows, Actions scripts, PR template, Dependabot |
| `root` | root | 10 | Repository root config, compose, security/readme/agents |
| `observability` | infra | 6 | Instrumentation dashboards/alerts/exporters |
| `apps/shared-auth` | app | 2 | Server-side authentication/session shared library (ADR 0018) |
| `contracts` | contracts | 1 | Shared protocol contracts (proto/gRPC/event schemas) |

## Dependency map (summary)

Edges are module→module. Full notes in `module-dependencies.csv` (31 rows). Includes declared service/app contracts, lightweight POM/`package.json` references, and explicit `STATION_GRAPHQL_URL` HTTP edges for Driver/Operator → Station (not visible to Maven/package scans). This is **not** a full AST import graph.

## Drift vs X-REPO-001 (2907 files @ `7f26cedb…`)

| Metric | Count |
| --- | ---: |
| Unchanged blob | 2895 |
| Blob changed | 12 |
| Added since baseline | 29 |
| Removed since baseline | 0 |

## Cross-module violations

0 path heuristics flagged (Java under apps/, path/module contradictions). See `cross-module-violations.csv`.

## OID encoding

CSV `blob` values use five space-separated 8-hex groups (same public-OID encoding as X-REPO-001). Concatenate to recover the canonical blob OID.

## Commands

```text
git fetch origin main
git rev-parse origin/main
git rev-parse origin/main^{tree}
python3 docs/audit/current-head/evidence/X-REPO-003/build_ownership_map.py
```

## Limits

- Path-prefix ownership aligned to AGENTS.md; does not assert a security line-read of every file.
- Dependency map is module-level and curated + light POM/package scans; unknown transitive edges may exist.
- Untracked local files remain excluded.
