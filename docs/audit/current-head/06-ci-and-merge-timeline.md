# 06 — CI failure and merge timeline

**Audited SHA:** `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e`  
**Observation:** 2026-12-02T13:26:07Z

## Workflow inventory

| Workflow file | Path filter | Concurrency cancel |
|---|---|---|
| authorization-service-ci.yml | yes | cancel-in-progress: true |
| authorization-flow-e2e.yml | yes | true |
| station-service-ci.yml | yes | true |
| operations-service.yml | yes | true |
| operator-web-ci.yml | yes | true |
| driver-web-ci.yml | yes | true |
| terraform-ci.yml | yes | (see file) |
| codeql.yml | — | true |
| security-scan.yml | — | true |
| local-observability-ci.yml | yes | true |

## Latest 100 runs sample

- Conclusions: cancelled 45, success 38, failure 16, in_progress/empty 1 (at sample time)
- Dominant workflows in sample: CodeQL, Security Scanning, Operator Web CI
- Main-branch cancelled: 15 each for Operator Web, CodeQL, Security Scanning in sample

## Merge-before-final-CI (Confirmed)

| PR | mergedAt (UTC) | Failing run | Run start | Notes |
|---:|---|---:|---|---|
| #459 | 2026-12-02T11:52:55Z | 46875552210 | 11:52:51Z | Operator Web failed ~12:03:30Z after merge |
| #460 | 2026-12-02T11:53:11Z | 46875596714 | 11:53:07Z | Operator Web failed ~12:03:55Z after merge |

## Operator Web browser failure (Confirmed)

Runs 46875596714 and 46875552210: 36 passed, 4 failed — sidebar collapse / Diagnostics / navigation outside viewport. Do not fix with `force: true`.

## CodeQL 429 (Confirmed)

Run 46875465045: Maven Central HTTP 429 for `spring-boot-maven-plugin:4.1.3`.

## Driver Web gap (Confirmed)

`.github/workflows/driver-web-ci.yml` runs only `pnpm test`. `apps/driver-web/package.json` scripts: `dev`, `build`, `start`, `test` only — no lint/tsc/e2e/a11y.

## Current audited SHA CI

- Security Scanning: success (46890424118)
- CodeQL: success (46890424342)
- Most product workflows: **skipped** (docs path filters)

## Proposed rulesets (do not apply in this PR)

Required checks (stable names): backend aggregate, Operator Web full, Driver Web full, security-scan, CodeQL, terraform validate, release-candidate workflow on release tags/SHAs.  
Main concurrency: never cancel verification for an immutable SHA.
