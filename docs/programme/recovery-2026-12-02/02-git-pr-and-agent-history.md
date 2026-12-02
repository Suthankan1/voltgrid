# 02 — Git, PR and concurrent-agent history

## 1. What is known

The owner reports a period in which many coding agents worked concurrently, approximately 47 PRs were open at one point, force-pushes occurred and CI failures accumulated.

The inspected current snapshot is different:

- No PRs were open at the time of the query.
- 259 remote branches were listed.
- The 200 most recently updated PR records included 179 merged and 21 closed-unmerged PRs.
- The first page of 100 included 89 merged and 11 closed-unmerged PRs.
- The second page of 100 included 90 merged and 10 closed-unmerged PRs.

The current snapshot cannot reconstruct the full peak concurrency by itself.

## 2. Closed-unmerged PRs requiring reconciliation

The following recent PRs were closed without merging in the first 100 PR records:

| PR | Subject | Branch | Required investigation |
|---:|---|---|---|
| #474 | OPS-02 operator tickets triage UI | `{branch}` | Malformed branch template; compare all unique changes with main |
| #470 | DRV-04 simulator command UI | `cursor/drv-04-simulator-command-ui-1521` | Compare with later simulator dispatch and UI changes |
| #436 | FLT-03 reimbursement UI | `cursor/flt-03-reimbursement-ui-1521` | Determine whether its unique work landed elsewhere |
| #426 | DRV-08 reservations UI | `feat/drv-08-reservations-ui` | Compare against later reservations UI |
| #395 | VG-205 sequence-gap completeness | `cursor/vg-205-unbounded-sequence-gap-c50c` | Compare with current bounded completeness logic |
| #402 | VG-204 peer-session dispatch retry | `cursor/vg-204-dispatch-peer-session-retry-c50c` | Compare with merged #422 |
| #420 | DRV-03 vehicle profile UI | `feat/drv-03-vehicle-profile-ui` | Compare with merged #419 |
| #417 | DRV-01 driver OIDC sign-in | `feat/drv-01-driver-oidc-signin` | Compare with merged #421 |
| #411 | VG-204 generation/frame TOCTOU | `cursor/vg-204-generation-frame-toctou-c50c` | Compare with replacement/fix branch and current tests |
| #405 | VG-205 connector optimistic locking | `cursor/vg-205-connector-row-version-c50c` | Compare with later connector row-version work |
| #400 | DRV-04 simulator dispatch path | `cursor/drv-04-simulator-dispatch-path-1521` | Compare with later simulator dispatch path |

The second page also contains older closed-unmerged test/verification PRs, including #366, #359, #337, #322, #319, #308, #342, #340, #334 and #368.

This list is a review queue, not a conclusion that all branches contain useful work.

## 3. Known replacement examples

The current PR metadata confirms:

- #419 is merged.
- #421 is merged.
- #422 is merged.
- #459 is merged.
- #460 is merged.
- #462 is merged.

The stale execution checkpoint lists #419, #421 and #422 as open/in flight. That checkpoint must be corrected after reviewing its full contents and related verification dossiers.

The agent must compare each closed PR's head commit with main and with its claimed replacement. A closed PR may be superseded, partially superseded or still contain unique behavior.

## 4. Malformed branch incident

PR #474's head branch is literally `{branch}`.

Required tasks:

1. Inspect PR metadata, body, comments, commits and changed-file patches.
2. Identify the automation/template responsible, if possible.
3. Verify whether the PR's changes exist in main.
4. Preserve any unique changes.
5. Inspect the branch-creation workflow or instructions.
6. Add branch-name validation to the relevant automation.
7. Add a test that rejects unresolved placeholders and invalid branch names.
8. Only after reconciliation, propose deletion of the malformed branch.

Do not delete the branch merely because its name is malformed.

## 5. Force-push investigation — evidence limitation

The limited public repository event data inspected in this audit did not provide a complete, authoritative force-push history.

Therefore this package does **not** assert a verified list of force pushes.

The audit agent must investigate, where access permits:

- PR timeline events such as head-ref force-push events.
- Commit comparisons for each suspect branch.
- PR commit histories.
- Branch update timestamps and actors.
- Local Git reflogs if a full clone or prior working copy is available.
- Organization audit logs if the owner has access.

For each confirmed event record:

- Branch.
- Previous SHA.
- New SHA.
- Actor.
- Timestamp.
- Commits that became unreachable.
- Whether any unique change was lost.
- Whether it was later recovered.

If the data is unavailable, explicitly mark the event as unverified. Do not infer a force-push from a changed head SHA alone.

## 6. Full reconciliation procedure

For every branch and PR:

1. Fetch the exact PR metadata and full patch.
2. Record base and head SHAs.
3. Compare the branch against current main.
4. Compare changed paths and patch hunks against later merged PRs.
5. Identify unique commits and unique code.
6. Inspect associated CI and review feedback.
7. Classify as merged, superseded, duplicate, abandoned, unique recoverable work or unknown.
8. Preserve branch refs until classification is approved.
9. Add a reconciliation row to the audit ledger.

## 7. Future concurrency policy

The owner has requested one coordinating agent rather than a large sub-agent team.

The implementation programme must therefore:

- Use one agent as repository owner/coordinator.
- Execute one microtask at a time by default.
- Use one scoped branch per task or small cohesive task group.
- Keep only one implementation PR active unless the owner explicitly changes the policy.
- Never start competing agents on the same repository.
- Never use force-push.
- Never push directly to main.
- Verify the remote head SHA after every push.
- Wait for all required CI checks to finish before asking for merge.
- Rebase or recreate a scoped branch safely if main advances; do not rewrite shared history.
- Keep the branch/PR ledger current.

This intentionally sacrifices parallel throughput for consistency and auditability.
