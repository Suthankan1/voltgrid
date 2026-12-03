# Execution checkpoint

Verified remote main on 2026-12-03 at `c387060dd8d3b9b8268028e8434557d384612358` after the owner merged the mapping in [PR #1118](https://github.com/Suthankan1/voltgrid/pull/1118).

[GitHub issue mapping](GITHUB-ISSUES.csv) records all 600 canonical tasks. Read [the mapping conventions](README.md#github-issue-mapping) and [verification evidence](EVIDENCE.md#batch-001-github-issue-verification) before changing issue links or queue positions.

CI-005-MEMBERSHIP (#517) closed after verifying the work merged in #516. [Closure evidence](https://github.com/Suthankan1/voltgrid/issues/517#issuecomment-7367208100)

Active task is CI-005 ([#518](https://github.com/Suthankan1/voltgrid/issues/518)) on `ci/authorization-flow-maven-bootstrap`. The [Maven build inventory](EVIDENCE.md#ci-005-maven-bootstrap-and-dependency-resolution) records the preflight gap, the scoped fix and residual risks. Verify hosted release and owner review in the scoped PR before advancing to CI-009 ([#519](https://github.com/Suthankan1/voltgrid/issues/519)).

AUD-NEW-012-DB ([#988](https://github.com/Suthankan1/voltgrid/issues/988)) merged through #595. The database contract passed five PostgreSQL cases in the checked merge candidate, whose tree matches main. Carry this evidence into #520's database slice reconciliation before starting AUD-NEW-012-RUNTIME ([#989](https://github.com/Suthankan1/voltgrid/issues/989)). Runtime wiring, key handling and independent-replica acceptance remain pending.

Ruleset 28591373 is disabled. The owner must restore effective main governance, confirm the required check set, then review and merge the CI-005 PR. See [B-GOV](BLOCKERS.md). At each merge, verify main and record the actual merge and check evidence.
