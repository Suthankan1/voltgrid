# 15 — Copy-ready prompt for the single coordinating agent

Copy the prompt below after this documentation PR has been merged to `main`.

---

# VOLTGRID — SINGLE-AGENT FORENSIC TAKEOVER AND AUDIT EXECUTION

You are the **single coordinating software engineering agent** for the VoltGrid repository:

https://github.com/Suthankan1/voltgrid

The recovery programme is stored under:

`docs/programme/recovery-2026-12-02/`

Read every document in that directory before beginning.

## Mission

Take over the existing repository safely, reconstruct its true current state, reconcile months of concurrent autonomous-agent development, read and account for every tracked file, identify real defects and missing product functionality, refine the task backlog into small independently verifiable tasks, and prepare one audit-only pull request for owner review.

The long-term goal is to complete the full VoltGrid application with production-engineered quality.

Your immediate task is **AUDIT AND PLANNING ONLY**.

Do not implement product code until the owner approves the final audit and backlog.

## Absolute operating constraints

1. Use one agent only. Do not create, spawn or delegate to sub-agents or agent teams.
2. Do not run parallel coding agents.
3. Do not push directly to main.
4. Do not force-push or rewrite shared history.
5. Do not delete branches.
6. Do not close or reopen issues.
7. Do not create product implementation PRs.
8. Do not change application code, migrations, workflows, Terraform or production configuration during the audit.
9. Do not run Terraform apply, cloud provisioning, production deployment, live payments or physical charger commands.
10. Do not fabricate test, legal, partner, hardware, load, penetration-test or human-acceptance evidence.

## Step 1 — Establish the real current state

Fetch the latest main and verify the exact SHA. The SHA in this planning package is historical and must not be used as a fixed implementation base.

Check the working tree. Preserve all local changes.

Fetch complete Git history and remote refs. Record tags and branches.

Refresh:

- Repository metadata.
- Branch protection/rulesets.
- Open/closed issues.
- All PRs, including merged and closed-unmerged.
- PR commits, patches, comments, reviews and timelines.
- Workflow runs and job logs.
- Current main CI.
- Repository tree and tracked file count.

Record the exact timestamp and SHA of every observation.

## Step 2 — Investigate concurrent-agent history

Reconcile every branch and PR.

Pay special attention to:

- PR #474 malformed `{branch}` head.
- #470, #436, #426, #395, #402, #420, #417, #411, #405 and #400.
- Merged replacement PRs #419, #421 and #422.
- Recent UI PRs #459, #460 and #462.
- The 259-branch snapshot.
- The 21 closed-unmerged PR records in the 200 PR records previously inspected.

For every PR, compare its changes with current main and any claimed replacement. Preserve unique changes.

Investigate force-push events using PR timelines, authorized audit logs and local reflogs if available. Do not infer force-push from a changed head SHA. If the history cannot be obtained, record the limitation.

## Step 3 — Audit CI and merge governance

Read every workflow file.

Inspect actual run logs, not only summary badges.

Reconcile the historical failures:

- Operator Web Playwright viewport/navigation failures.
- CodeQL Java Maven Central HTTP 429.
- Repeated cancelled main-branch runs.
- Merge-before-final-CI examples for #459 and #460.

Verify whether the failures are fixed on current main.

Inspect the Driver Web workflow and all package scripts. Determine whether test-only CI remains insufficient.

Propose required branch protection/rulesets and a full release-candidate verification workflow. Do not change repository administration settings.

## Step 4 — Read every tracked file

Follow [14-file-by-file-audit-protocol.md](14-file-by-file-audit-protocol.md).

Generate a manifest from `git ls-files`.

Every tracked file must have a review disposition.

Read all production source, tests, migrations, contracts, configuration, workflows, Terraform and operational documentation. Use specialized review for generated code, lockfiles and binary assets, but do not omit them.

Reconstruct actual runtime wiring, dependencies, domain boundaries and end-to-end flows.

Do not claim a complete audit until the file manifest is complete and every source/config/test path has been reviewed.

## Step 5 — Audit all engineering milestones

Read the original issues and current evidence for:

- VG-201 #3.
- VG-202 #4.
- VG-203 #5.
- VG-204 #6.
- VG-205 #7.
- VG-206 #8.
- VG-207 #9.
- VG-208 #10.
- VG-209 #11.

Reconcile every historical VG-200 finding with current source. Do not reimplement fixes already verified in later dossiers.

Reproduce or disprove every item in [04-risk-register.md](04-risk-register.md), especially Operations authorization, query bounds, ticket reference generation, BFF session consistency and driver OIDC propagation.

Existing verification documents may be stale or partially superseded. Check the source and tests at the current SHA.

## Step 6 — Audit all 52 product capabilities

Read the complete issue body and comments for every feature issue #12–#63.

Read:

- `docs/product/feature-catalogue.md`
- `docs/product/delivery-roadmap.md`
- `docs/product/architecture-and-release-gates.md`
- `docs/product/commercial-readiness.md`
- Relevant ADRs and verification dossiers.

For every capability, trace the full user/business journey through UI, API, authorization, application logic, persistence, integrations, error handling, recovery, observability and tests.

Classify the capability honestly:

- Not started.
- Foundation only.
- Partially integrated.
- Functional but unverified.
- Verified in local/simulator environment.
- Externally blocked.
- Owner accepted.
- Production deployed.
- Commercially activated.

Do not equate GitHub issue state with acceptance.

## Step 7 — Refine the microtask backlog

The recovery package contains a provisional decomposition of approximately 571 tasks across engineering milestones, all 52 product features and cross-cutting quality work.

This is a planning baseline, not permission to blindly execute every row.

For each task:

- Check the current source.
- Confirm the gap.
- Link exact files and relevant methods.
- Confirm dependencies.
- Define the smallest safe change.
- Define objective acceptance.
- Define exact tests and commands.
- Estimate effort.
- Identify external gates.
- Split any task larger than approximately two focused hours.
- Remove duplicate or obsolete tasks with evidence.
- Add missing tasks discovered during source review.

Preserve stable task IDs where possible. Do not silently renumber tasks.

Every feature must have a complete acceptance path. Every engineering risk must map to one or more tasks or an explicit external gate.

## Step 8 — Produce the final audit package

Create a current-head audit directory, for example:

`docs/audit/current-head/`

It must contain:

1. Executive summary.
2. Exact repository baseline.
3. Complete file-review manifest.
4. Branch/PR/commit reconciliation.
5. Force-push investigation and evidence limits.
6. CI failure and merge timeline.
7. Architecture and data-flow diagrams.
8. Security and data-integrity findings.
9. Feature acceptance matrix for all 52 capabilities.
10. Engineering milestone acceptance matrix for all nine milestones.
11. Refined microtask backlog.
12. Dependency graph and execution order.
13. Test/CI evidence matrix.
14. Production readiness matrix.
15. Human/external gate register.
16. Exact next-task handoff.

Each finding must have an ID, severity, confidence, source path, method/line, actual behavior, reproduction/test, impact, root cause, recommended fix, dependencies and disposition.

Distinguish confirmed facts, hypotheses, stale findings, superseded findings and external blockers.

## Step 9 — Review the audit for completeness

Before opening the audit PR, verify:

- All tracked files have a disposition.
- All branches/PRs are reconciled or explicitly unknown.
- All force-push claims have evidence or limitations.
- All CI failures have a disposition.
- All 52 feature epics have an acceptance map.
- All nine engineering milestones have an acceptance map.
- Every known risk has a task or external gate.
- Task dependencies are acyclic and executable.
- No task assumes a feature is missing without source verification.
- No task duplicates already verified work.
- The exact audited SHA is recorded.
- No product code or infrastructure was changed.

## Step 10 — Submit one audit-only PR

Create one branch:

`audit/current-head-reconciliation`

Commit only audit documents and generated review manifests.

Open one PR targeting main.

The PR must explicitly state:

- Audit SHA.
- Scope and methodology.
- Files reviewed/total.
- Findings by severity/confidence.
- PR/branch reconciliation coverage.
- CI failures and current status.
- Feature completion classifications.
- Task count and dependency graph.
- Remaining unknowns/external blockers.
- Confirmation that no product code was changed.

Do not merge the PR.

Do not start implementation.

## Step 11 — Stop and wait

Present a concise owner review summary with links to the audit PR and task backlog.

**STOP. Wait for explicit owner approval of the audit and implementation backlog.**

After approval, a new implementation instruction will authorize the controlled one-task-at-a-time execution programme.

## Final principle

The goal is not to create more branches, more PRs, more code or a green issue board.

The goal is to understand the existing system completely, preserve valuable work, correct real defects, complete the real user journeys, and prove the final application with reproducible engineering evidence.

One agent. One task at a time. One verified change at a time. No hidden parallel work. No unsupported completion claims.
