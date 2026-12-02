# VoltGrid recovery and completion programme

**Programme date:** 2026-12-02  
**Repository:** [Suthankan1/voltgrid](https://github.com/Suthankan1/voltgrid)  
**Baseline main SHA:** `d38504df3e05752bfadb2768178c52ad897d833e`  
**Baseline commit:** `feat(mic-01): operator micromobility UI (fail-closed) (#462)`  
**Baseline commit time:** 2026-12-02 11:53:30 UTC  
**Master tracking issue:** [#64](https://github.com/Suthankan1/voltgrid/issues/64)

## Why this package exists

VoltGrid has undergone a high-volume sequence of autonomous-agent branches, PRs, merges and CI runs. The latest repository snapshot has no open PRs, but it still has 259 remote branches, 21 closed-unmerged PRs among the 200 most recently updated PR records inspected, repeated cancelled main-branch checks, repeated Operator Web browser-test failures, a malformed branch name, stale execution documents and an unprotected main branch.

The repository already has a substantial feature catalogue and nine engineering milestones. Many product capabilities are explicitly classified as **foundation landed, acceptance pending**. This programme prevents those foundations from being mistaken for completed product workflows.

The goal is not to create more PRs or close issues. The goal is to understand the current system, reconcile every previous change, identify the real remaining work, and complete it with controlled, evidence-based engineering.

## Important status limitation

This is a **planning and recovery package based on a remote GitHub snapshot and sampled source inspection**. It is not a claim that every source file has already been read line by line, every branch reconciled, every finding reproduced, or the complete test suite executed.

The next repository-connected agent must perform the full local forensic audit described in [15-single-agent-audit-prompt.md](15-single-agent-audit-prompt.md), update the provisional findings and refine this task backlog against the actual checkout before implementation begins.

Every source-level concern in [04-risk-register.md](04-risk-register.md) has a confidence label. Suspected or conflicting findings must be reproduced or disproven, not blindly implemented.

## Provisional task decomposition

The current package contains approximately **571 audit-first work items**:

- 91 engineering microtasks across VG-201–VG-209.
- 416 product microtasks across all 52 product capabilities.
- 64 cross-cutting repository, CI, backend, frontend, security, infrastructure and release tasks.

See [16-task-index-and-sizing.md](16-task-index-and-sizing.md). This is a provisional decomposition. The local audit agent must validate, split, remove, supersede or add tasks after reading the complete repository. No task authorizes duplicate implementation.

## Document index

| Document | Purpose |
|---|---|
| [00-context-and-problem-statement.md](00-context-and-problem-statement.md) | Detailed explanation of what happened and why recovery is needed |
| [01-repository-baseline.md](01-repository-baseline.md) | Exact observed GitHub/repository baseline |
| [02-git-pr-and-agent-history.md](02-git-pr-and-agent-history.md) | PR/branch/merge/force-push reconciliation requirements |
| [03-ci-and-merge-governance.md](03-ci-and-merge-governance.md) | Actual CI failures, cancelled runs and delivery controls |
| [04-risk-register.md](04-risk-register.md) | Known, suspected, stale and externally gated risks |
| [05-engineering-microtask-backlog.md](05-engineering-microtask-backlog.md) | Microtasks for VG-201 through VG-209 |
| [06-product-backlog-phase-a-b.md](06-product-backlog-phase-a-b.md) | Microtasks for the security and charging foundations |
| [07-product-backlog-phase-c.md](07-product-backlog-phase-c.md) | Driver and billing pilot microtasks |
| [08-product-backlog-phase-d.md](08-product-backlog-phase-d.md) | Commercial expansion microtasks |
| [09-product-backlog-phase-e-f.md](09-product-backlog-phase-e-f.md) | Differentiation and advanced energy microtasks |
| [10-cross-cutting-engineering-tasks.md](10-cross-cutting-engineering-tasks.md) | Repository-wide CI, deployment, observability, UX and quality tasks |
| [11-dependency-and-execution-order.md](11-dependency-and-execution-order.md) | Dependency-aware sequence and feature index |
| [12-acceptance-evidence-and-release-rules.md](12-acceptance-evidence-and-release-rules.md) | Definition of done and evidence rules |
| [13-human-and-external-gates.md](13-human-and-external-gates.md) | Human, legal, partner, hardware and production approvals |
| [14-file-by-file-audit-protocol.md](14-file-by-file-audit-protocol.md) | Exhaustive source review protocol |
| [15-single-agent-audit-prompt.md](15-single-agent-audit-prompt.md) | Copy-ready prompt for the single coordinating agent |
| [16-task-index-and-sizing.md](16-task-index-and-sizing.md) | Task counts, prefixes and sizing rules |
| [17-github-issue-state-snapshot.md](17-github-issue-state-snapshot.md) | Current issue states versus actual acceptance |

## Mandatory sequence

1. Owner reviews and merges this documentation PR.
2. One repository-connected coding agent checks out the merged main.
3. That agent completes the full Git, PR, CI, source, feature and infrastructure audit.
4. The agent reconciles, adds, removes or splits provisional microtasks using source evidence.
5. The agent submits one audit-only PR containing the final file-review manifest, verified risk register, reconciled feature matrix and refined backlog.
6. The owner approves the audit and task backlog.
7. Only then does controlled implementation begin, one task at a time.

**No product implementation is authorized by this package.**

## Non-negotiable delivery model

- One coordinating agent. No automatically spawned sub-agent teams.
- One active microtask at a time by default.
- No direct push to `main`.
- No force-push or history rewrite.
- No mass PR creation.
- No merge while required checks are pending or failing.
- No deletion of branches before their unique work is reconciled.
- No destructive migration or production operation without explicit approval.
- Existing successful implementation must be preserved.
- Existing Flyway migrations must not be rewritten.
- Every completion claim must cite a commit, test result, CI run and remaining limitation.

## Status vocabulary

Use these distinct states:

- **Observed:** directly seen in the repository/API/log.
- **Confirmed:** reproduced or supported by current source and test evidence.
- **Suspected:** credible concern requiring local reproduction.
- **Superseded:** historical issue replaced by a verified later implementation.
- **Disproven:** current evidence demonstrates the concern is not present.
- **Blocked:** requires owner, counsel, provider, hardware or external evidence.
- **Verified:** acceptance criteria passed on a named SHA.
- **Accepted:** owner-approved completion.

Do not equate GitHub issue state, PR merge state, CI success, feature foundation or commercial readiness.
