# 02 — Exact repository baseline

**Observation timestamp (UTC):** 2026-12-02T13:26:07Z

| Item | Value |
|---|---|
| Repository | https://github.com/Suthankan1/voltgrid |
| Default branch | main |
| Audited SHA | `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e` |
| Parent SHA | `d38504df3e05752bfadb2768178c52ad897d833e` |
| Subject | docs: add VoltGrid recovery and microtask programme |
| AuthorDate | 2026-12-02T18:42:24+05:30 |
| CommitDate | 2026-12-02T18:50:23+05:30 |
| History depth | 799 commits; not shallow |
| Tags | v0.1.0, v0.2.0 |
| Tracked files (`git ls-files`) | 2709 |
| Remote branches | 261 |
| Open PRs | 0 |
| PRs listed (state=all, limit 500) | 413 (merged 385, closed-unmerged 28) |
| Open issues | 44 (includes #64) |
| main.protected | **false** |
| Rulesets | **[]** |
| Visibility | public |
| Working tree at audit start | clean |
| OS/runtime | Darwin arm64; OpenJDK 25.0.4.1; Node v24.22.3; Maven 3.9.16; gh 2.101.0 |

## Extension counts (tracked)

| Ext | Count |
|---|---:|
| java | 1266 |
| md | 600 |
| ts | 225 |
| tsx | 178 |
| mjs | 156 |
| sql | 86 |
| py | 77 |
| tf | 21 |
| yml/yaml | 22 |

## Top-level shape

`.github/`, `apps/` (operator-web, driver-web), `contracts/`, `docs/`, `infrastructure/`, `integration-tests/`, `observability/`, `services/` (authorization, station, operations), `tests/`.

## CI on audited SHA (2026-12-02T13:26:07Z)

| Workflow | Conclusion | Run |
|---|---|---|
| Security Scanning | success | https://github.com/Suthankan1/voltgrid/actions/runs/46890424118 |
| CodeQL Analysis | success | https://github.com/Suthankan1/voltgrid/actions/runs/46890424342 |
| Operator Web / Driver Web / service CIs | **not triggered** | docs-only path filters |

Planning-package baseline SHA `d38504df3e05752bfadb2768178c52ad897d833e` remains the last micromobility UI tip before this docs commit.
