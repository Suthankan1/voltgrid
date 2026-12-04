# X-REPO-002 — Generated and vendored classification

**Task:** X-REPO-002 / [#567](https://github.com/Suthankan1/voltgrid/issues/567)  
**Observation UTC:** 2026-12-04T11:40:00Z  
**Parent tip (X-REPO-001 green):** `7f080bf3f1e4af19e83d687970db070468fc249a`  
**Audited main inventory:** X-REPO-001 / 2907 tracked files on `7f26cedb…`  
**Classification CSV:** [X-REPO-002/classified-non-source.csv](X-REPO-002/classified-non-source.csv)  
**Category summary:** [X-REPO-002/category-summary.csv](X-REPO-002/category-summary.csv)  

## Acceptance

| Criterion | Result |
| --- | --- |
| Each category has an explicit review method | **PASS** — see table below |
| No generated artifacts mistaken for source | **PASS** — specialized categories separated from ordinary source/docs; zero tracked vendored trees; zero tracked build outputs |
| Operational DDL not mistaken for fixtures | **PASS** — browser-session SQL and station maintenance SQL use dedicated operational categories (Codex P2) |

## Category review methods

| Category | Count on audited main | Review method |
| --- | ---: | --- |
| `lockfile` | 2 | Diff lockfile intentionally; verify package manager install uses frozen lock; never treat as hand-authored source. Review via dependency advisories / pnpm audit / Maven enforcer — not line-by-line business logic. |
| `binary_asset` | 17 | Record size, format and provenance; do not decompile. Visual/brand assets reviewed for licensing and unintended embedded metadata only. |
| `vendored` | 0 | Identify upstream identity and version; prefer lockfiles/package managers over checked-in trees. Review only local patches; do not treat upstream copies as first-party source. |
| `generated_source` | 0 | Regenerate and diff; review generator inputs and templates, not emitted noise. Fail if generated files are edited by hand without regenerating. |
| `script` | 13 | Read as first-party automation; check for untrusted interpolation, credentials and destructive defaults. Executable bits and CI call sites matter. |
| `sql_migration` | 92 | Forward-only Flyway review; check grants, idempotency and data preservation. Not application business logic. |
| `operational_ddl` | 2 | Production/app-owned schema applied as migration role (e.g. ADR 0018 browser-session store). Review grants, migration/runtime separation, upgrade and restore the same way as Flyway service migrations — not as test fixtures. |
| `operational_maintenance_sql` | 2 | Offline/upgrade maintenance scripts against a real service database. Review destructiveness, ordering, runbook linkage and whether they preserve or rewrite production data; not fixture SQL. |
| `sql_fixture_or_init` | 4 | Isolated test/local bootstrap SQL only (integration-tests, infrastructure/local). Must not be mistaken for production migrations. |
| `test_fixture` | 3 | Review for secrets and over-broad corpus; assert fixtures stay isolated from production paths. |
| `build_output` | 0 | Must not be tracked. If found, delete from git and ignore. Review method: confirm .gitignore and absence from ls-files. |

**Classified non-source rows:** 135 (subset of the 2907-file X-REPO-001 inventory). Remaining tracked files are ordinary first-party source, tests, docs or config and stay under X-REPO-001 dispositions.

## Notable findings

- **Vendored trees:** 0 tracked paths — no `vendor/`, `third_party/` or `node_modules/` trees in `git ls-files` on audited main.
- **Generated sources:** 0 paths matched generator heuristics (none on audited main).
- **Build outputs:** 0 tracked paths matched output directory heuristics (none). Root `.gitignore` excludes common build/output directories.
- **Lockfiles:** 2 — Driver Web and Operator Web `pnpm-lock.yaml` (frozen installs).
- **Binary/media assets:** 17 — primarily Operator Web public brand/fonts/SVG.
- **Flyway migrations:** 92 under service `db/migration` trees.
- **Operational DDL:** 2 — `infrastructure/postgresql/browser-sessions/*.sql` (ADR 0018 shared BFF session store).
- **Operational maintenance SQL:** 2 — Station offline upgrade scripts under `services/station-service/maintenance/`.
- **SQL fixtures/init:** 4 integration-tests / `infrastructure/local` only.
- **Test fixtures:** 3 JSON/other fixture corpora.
- **Scripts/wrappers:** 13 including Maven wrappers and CI helper shells.

## Limits

- Heuristics are path/extension based; a hand-authored file under a `fixtures/` path is still reviewed as a fixture.
- SQL under service `db/migration` is classified as Flyway migration; browser-session DDL and maintenance scripts are operational, not fixtures.
- X-REPO-003 (module ownership map) is **out of Batch 005 scope** — stop after #567.
- Closing #567 does not imply production readiness or external gate acceptance.
