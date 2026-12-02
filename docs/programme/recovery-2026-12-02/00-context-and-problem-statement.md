# 00 — Context and problem statement

## 1. The problem we are solving

The repository has been developed through many autonomous coding-agent executions. The owner reports that multiple agents worked concurrently, opened a large number of pull requests (approximately 47 open at one point), pushed repeatedly, force-pushed branches and produced many CI failures over a period of months.

The current repository is not necessarily broken everywhere. A substantial amount of work was merged. The problem is that the project no longer has a trustworthy, single, evidence-backed account of:

1. Which agent-created changes were merged.
2. Which changes were closed without merging.
3. Which closed PRs were superseded and which may contain unique unfinished work.
4. Whether a merged feature is actually integrated end to end.
5. Whether failures were application defects, infrastructure noise, workflow defects or cancellation.
6. Whether the latest code still satisfies earlier acceptance criteria.
7. Whether existing tests actually exercise production configuration and real cross-service behavior.
8. Which capabilities are foundations, which are complete and which remain disabled.
9. What must be implemented next, in what order and with what evidence.

This is a repository-recovery and product-completion problem, not simply an issue-closing exercise.

## 2. Observed GitHub snapshot

At the inspected baseline:

- `main` was `d38504df3e05752bfadb2768178c52ad897d833e`.
- There were no currently open pull requests.
- The first 200 PR records returned by the updated PR listing contained 179 merged and 21 closed-unmerged records.
- The first three branch-list pages contained 259 remote branches.
- Main was reported as `protected: false`.
- The repository rulesets endpoint returned an empty array.
- There were 44 open issue records, including master issue #64.
- The repository tree contained 3,190 entries, of which 2,690 were files.

The current zero-open-PR state does not disprove the owner's report that dozens of PRs were open concurrently in an earlier period. It only describes the inspected snapshot.

## 3. Concrete delivery-process failures

### 3.1 A malformed branch name reached a PR

PR [#474](https://github.com/Suthankan1/voltgrid/pull/474) used the literal branch name `{branch}`.

That is a concrete branch/template substitution failure. The PR was closed without merging. The branch and its unique changes must be reconciled before cleanup.

### 3.2 PRs were merged before their final CI completed

PR [#460](https://github.com/Suthankan1/voltgrid/pull/460) was merged at 2026-12-02 11:53:11 UTC. Its Operator Web CI run [#46875596714](https://github.com/Suthankan1/voltgrid/actions/runs/46875596714) started at 11:53:07 UTC and completed with failure at approximately 12:03:55 UTC.

PR [#459](https://github.com/Suthankan1/voltgrid/pull/459) was merged at 11:52:55 UTC. Its Operator Web CI run [#46875552210](https://github.com/Suthankan1/voltgrid/actions/runs/46875552210) started at 11:52:51 UTC and later failed at approximately 12:03:30 UTC.

These examples demonstrate that the PRs were merged before those final workflow runs completed. Main had no branch protection at the inspected snapshot. The agent must inspect the complete PR check timeline and determine whether any earlier required checks existed; do not assume these were the only checks.

### 3.3 Many main checks were cancelled during rapid pushes

Among the latest 100 workflow runs, 16 main-branch runs each for Operator Web CI, CodeQL Analysis and Security Scanning were cancelled. This is consistent with a concurrency configuration that cancels earlier main runs when later commits arrive.

The latest main SHA eventually had three successful runs, but this does not mean every intermediate main commit had a completed verification result.

### 3.4 Browser regressions repeatedly failed

Two observed Operator Web runs each reported 36 passing browser tests and four failures.

The failures included:

- Sidebar collapse control outside the viewport.
- Diagnostics navigation link outside the viewport.
- The navigation/accessibility regression suite.
- Operator navigation/pagination/failure-state coverage.

The relevant run logs show Playwright found the elements, considered them visible and enabled, but reported them outside the viewport when clicking. The agent must inspect the traces, reproduce at the affected viewport and fix the actual layout/navigation behavior. Do not weaken tests with forced clicks or larger timeouts as a substitute for correcting the UI.

### 3.5 CodeQL Java build failure was an external dependency-resolution failure

CodeQL run [#46875465045](https://github.com/Suthankan1/voltgrid/actions/runs/46875465045) failed while resolving Spring Boot Maven Plugin 4.1.3 from Maven Central, which returned HTTP 429 Too Many Requests.

This is a dependency-resolution/rate-limit failure, not proof of a Java source compilation defect. The build workflow should use resilient dependency caching/retry policy without hiding genuine build failures.

## 4. Documentation drift

The current main SHA is `d38504df3e05752bfadb2768178c52ad897d833e`.

However, `docs/development/autonomous-execution/programme-status.md` and `execution-checkpoint.md` identify `642936624a70af021a6ed0de82252af1ae819444` as main and list PRs #419, #421 and #422 as still in flight.

The current PR metadata shows:

- #419 merged.
- #421 merged.
- #422 merged.

The current main tip is later still, at PR #462.

Therefore the existing autonomous-execution checkpoint is stale and must not be used as the execution starting point without reconciliation.

The historical audit dossiers also refer to several earlier main tips. They remain valuable evidence but are not current-head proof.

## 5. Product completion ambiguity

The master issue [#64](https://github.com/Suthankan1/voltgrid/issues/64) tracks 52 product capabilities and nine engineering milestones.

The feature catalogue explicitly states that “foundation landed” means a technical foundation exists, not that the commercial capability is complete.

This distinction is essential. A UI page, GraphQL schema, persistence entity, simulator adapter or fail-closed gate is not necessarily an end-to-end feature.

For every feature, the audit must identify the actual user journey and trace it through the backend, persistence, authorization, integrations, failure handling, UI and evidence.

## 6. What this programme must produce

The output is not another generic roadmap. It must be a repository-specific engineering work order containing:

- A complete tracked-file manifest.
- A reconciled branch/PR/commit ledger.
- A CI failure and cancellation register.
- A current architecture and data-flow map.
- A verified risk register.
- A feature-by-feature acceptance matrix.
- Hundreds of small implementation and verification tasks.
- A dependency graph.
- A single-agent execution protocol.
- Human and external gates.
- A final release acceptance checklist.

## 7. What this programme must not do

- Do not start coding during the forensic audit.
- Do not create parallel sub-agent teams.
- Do not reimplement features that already pass acceptance.
- Do not delete old branches before recovering unique changes.
- Do not treat closed GitHub issues as proof of acceptance.
- Do not treat green path-filtered CI as full-system verification.
- Do not call a simulator result physical-hardware evidence.
- Do not call a disabled integration production-ready.
- Do not deploy AWS resources, process real payments or issue physical charger commands.

The owner must approve the refined audit and backlog before implementation starts.
