# Required checks for main

CI-009 ([#519](https://github.com/Suthankan1/voltgrid/issues/519)) defines and verifies the technical gate. AUD-NEW-007 ([#527](https://github.com/Suthankan1/voltgrid/issues/527)) tracks owner enforcement.

## Observed protections

On 2026-12-03, GitHub returned an empty effective rules list for `main` and HTTP 404 `Branch not protected` for legacy protection. [Ruleset 28591373](https://github.com/Suthankan1/voltgrid/rules/28591373) was disabled. Its saved configuration blocks deletion and non-fast-forward updates, requires PRs with resolved conversations and strict status checks, and lists no bypass actors. It requires zero approving reviews. The six saved check contexts use GitHub Actions as their source.

## Check contexts

| Required check | Workflow and applicability |
| --- | --- |
| `Release candidate result` | [Release candidate verification](../../../.github/workflows/release-candidate.yml). Runs for every PR targeting `main`. The scope check runs on the checked-out test merge tree. PRs with a nonempty diff made up exclusively of Markdown and CSV under `docs/` require CodeQL and the security scan. Every other PR and every manual release run requires the full suite. |
| `Validate branch name` | [Branch naming](../../../.github/workflows/branch-name.yml). Runs on every PR and branch push, with a stable job name. On PRs it validates the source branch. |
| `Analyze (java-kotlin)` and `Analyze (javascript-typescript)` | [CodeQL Analysis](../../../.github/workflows/codeql.yml). Both native checks run on PRs to `main` without path filters and are also enforced through the release result. |
| `Backend SBOM & SCA (CycloneDX)`, `Frontend SCA (pnpm audit)`, `Secret Scanning (Gitleaks)`, and `Terraform IaC (Trivy)` | [Security Scanning](../../../.github/workflows/security-scan.yml). All four native checks run on PRs to `main` without path filters and are also enforced through the release result. |

Keep the six existing contexts during rollout. Add the branch-name and release-result contexts once emitted on the target branch. A full run covers Station, Authorization, Operations, Authorization Flow, Operator and Driver web, live membership, Terraform, observability, CodeQL, security, all service image scans, database restore and the local telemetry route. The release result is the stable context for these checks. The standalone service, browser, Terraform and observability workflows use path filters, so their individual contexts are unsuitable as unconditional requirements. GitHub treats a skipped workflow differently from a skipped job. [GitHub required-check behavior](https://docs.github.com/en/pull-requests/how-tos/merge-and-close-pull-requests/troubleshooting-required-status-checks)

The release workflow has no cancellation group. The standalone service, frontend, Terraform, observability, CodeQL and security workflows scope superseded-run cancellation to the same PR. Other events use the run ID, so pushing to `main` does not cancel verification for an earlier commit.

The release check runs after its dependencies with `always()`. A scope failure, required job failure, cancellation, missing result or unexpected skip fails the gate. For documentation scope the application and infrastructure suites must be explicitly skipped and both security and CodeQL must pass. Each run archives `verification.json` with the tested commit, workflow run, scope and suite conclusions. The first CI-005 candidate provides a prior hosted example where image build and membership failures reached the release gate. The scope and result regression suite covers the updated gate's full and documentation paths. [Hosted failure propagation](https://github.com/Suthankan1/voltgrid/actions/runs/47035455434/job/144015760579)

## Owner enforcement and verification

1. Review and land the technical gate through a scoped PR. Keep merge queues disabled until the workflows supplying every required context support and have verified the `merge_group` event. [GitHub merge-queue requirements](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/configuring-pull-request-merges/managing-a-merge-queue)
2. Activate ruleset 28591373 for the exact ref `refs/heads/main`. Require all eight check contexts listed above with GitHub Actions selected as the expected source. Enable strict status checks so the candidate must be current with `main`.
3. Require a pull request, at least one independent approving review, dismissal of stale approvals and resolution of all review conversations. Require an eligible reviewer who differs from the PR author and latest contributor to approve the latest reviewable push. Arrange independent reviews before enabling this rule if the owner currently works alone.
4. Retain deletion and force-push blocks. Keep bypass actors empty, including administrators. Confirm the repository owner’s policy for who performs merges.
5. Verify the active ruleset and effective main rules using `gh api repos/Suthankan1/voltgrid/rulesets/28591373` and `gh api repos/Suthankan1/voltgrid/rules/branches/main`. Check a later documentation-only PR for a successful gate with intentionally skipped suites and a full PR for the expected complete results. Verify that a failed check, stale branch and unresolved or missing review each block merging. Record the results in #527 before closing the owner task.

If the configuration needs adjustment, review the effect on pending PRs before changing required contexts. Use the owner's administrative process for settings changes. The technical task and its PR do not activate enforcement.
