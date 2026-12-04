# VoltGrid live completion tracker

Baseline inspected: `5bd882ca406dbfe5adc935a892c3f6c8e88f14d9` (merged #513). This directory is the canonical execution state, not a replacement for the original acceptance criteria.

## Start here

Read [CHECKPOINT.md](CHECKPOINT.md), [TASKS.csv](TASKS.csv), [BLOCKERS.md](BLOCKERS.md) and the original issue. Refresh main and PR/CI state. Select one dependency-ready task; inspect source and verify existing behavior before implementing. Follow the [single-agent branch protocol](SINGLE-AGENT-BRANCH-PROTOCOL.md): one active task and one PR; do not launch sub-agents, force-push, push directly to main or bypass checks. Use the repository PR template. Merge only with applicable successful checks and required reviews (owner ordinary merge commit).

## Sources

- [Recovery programme](../../programme/recovery-2026-12-02/README.md) and [forensic audit](../../audit/current-head/README.md): historical requirements and observations.
- [TASKS.csv](TASKS.csv): authoritative live task state.
- [ISSUE-ACCEPTANCE.csv](ISSUE-ACCEPTANCE.csv) and [closure rules](ISSUE-ACCEPTANCE.md): issue-level evidence.
- [PROGRESS.md](PROGRESS.md), [CHECKPOINT.md](CHECKPOINT.md), [EVIDENCE.md](EVIDENCE.md), [DECISIONS.md](DECISIONS.md), [BLOCKERS.md](BLOCKERS.md): supporting state.

Import: 595 unique task IDs (91 engineering, 416 product, 64 cross-cutting, 12 CI, 12 audit). The historical 531-row CSV omitted all 64 X-* tasks. All old IDs preserved. Source links are repository-relative paths plus line numbers at the baseline. No temporary file needed. Initial rows are not claims of missing code or completed acceptance; merged work is candidate evidence only.

## GitHub issue mapping

[GITHUB-ISSUES.csv](GITHUB-ISSUES.csv) maps each task to its GitHub issue. `Triage` positions come from the live issue bodies and preserve #517–#526 as the first ten. `Ledger row` is the one-based data row in TASKS.csv when the issue has no verified triage position. Check dependencies before selecting work.

The parent column follows the canonical ledger and the corresponding delimited GitHub index. AUD-NEW-012 (#520) and AUD-NEW-011 (#521) are indexed under #64 and reference engineering issues #4 and #7 respectively. The database and runtime children (#988 and #989) are indexed under #4 and link back to #520.

## Ledger fields

task_id is immutable; preserve parent IDs when splitting. feature_id and issue identify scope (#64 for cross-cutting). title, description, acceptance and source retain task requirements. targets and dependencies must be refined from code; blanks mean untriaged, not necessarily none. Dependencies are semicolon-separated IDs. Product rows initially depend on their own -01 trace; full ordering remains to be reconciled. Priority P0–P3 or UNTRIAGED.

Dispositions: VERIFY, IMPLEMENT, ALREADY_VERIFIED, SUPERSEDED, DISPROVEN, SPLIT, BLOCKED_EXTERNAL, BLOCKED_ENVIRONMENT.
Statuses: NOT_STARTED, READY, IN_PROGRESS, BLOCKED, IMPLEMENTED, TESTING, VERIFIED, PR_OPEN, MERGED, ACCEPTED, SUPERSEDED, DISPROVEN.

candidate_evidence is a lead, never proof. verified_sha is actual tested source SHA; test_evidence records commands/results. implementation_sha, pr_url and ci_url record actual evidence. blocker identifies missing evidence/owner/action. updated_at is ISO date.

## Maintenance

Set IN_PROGRESS on the scoped task branch. Record exact tests and evidence before VERIFIED. Do not invent future commit or merge SHA; record actual merge evidence in the next safe ledger update. An already-verified task may not need a new PR. Preserve superseded/disproven rows with evidence and split parent IDs with child references. Do not count split parents as complete until child acceptance is reconciled. Update checkpoint after each task or interruption. Do not open competing tracker PRs. Derive counts from ledger, not memory.

Validate from repository root: `python3 docs/development/completion/validate_tracker.py`. This checks IDs, coverage, dependency graph, status/evidence constraints and prints counts; it cannot prove remote CI or the truth of evidence. No application behavior changes.
