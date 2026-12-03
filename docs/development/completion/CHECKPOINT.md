# Execution checkpoint

Verified remote main on 2026-12-03 at `fe96ef8d9216f5850c94c8cd392fdaad8c45506d` ([PR #595](https://github.com/Suthankan1/voltgrid/pull/595)). GitHub reported zero open PRs at Batch 001 preflight.

[GitHub issue mapping](GITHUB-ISSUES.csv) records all 600 canonical tasks. Read [the mapping conventions](README.md#github-issue-mapping) and [verification evidence](EVIDENCE.md#batch-001-github-issue-verification) before changing issue links or queue positions.

Batch 001 starts with CI-005-MEMBERSHIP ([#517](https://github.com/Suthankan1/voltgrid/issues/517)). PR #516 already delivered the fix and the ledger already records it as merged. The [verification evidence](EVIDENCE.md#membership-build-dependency-failure) supports issue closure with an evidence comment. CI-005 ([#518](https://github.com/Suthankan1/voltgrid/issues/518)) is next after #517 reconciliation and owner review and merge of the mapping PR. Keep one active PR.

AUD-NEW-012-DB ([#988](https://github.com/Suthankan1/voltgrid/issues/988)) merged through #595. The database contract passed five PostgreSQL cases in the checked merge candidate, whose tree matches main. Carry this evidence into #520's database slice reconciliation before starting AUD-NEW-012-RUNTIME ([#989](https://github.com/Suthankan1/voltgrid/issues/989)). Runtime wiring, key handling and independent-replica acceptance remain pending.

Ruleset 28591373 is disabled. The owner must restore effective main governance, confirm the required check set, then review and merge the mapping PR. See [B-GOV](BLOCKERS.md). At each merge, verify main and record the actual merge and check evidence.
