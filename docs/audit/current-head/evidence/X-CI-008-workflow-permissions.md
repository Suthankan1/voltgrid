# X-CI-008 workflow permissions verification

Current baseline `8a9fa5079e09975a8daa50d6ff0b9528bb3ba792` (Batch 004 / 07 tip). This refresh is evidence for [X-CI-008 #555](https://github.com/Suthankan1/voltgrid/issues/555). It credits [CI-010 #535](https://github.com/Suthankan1/voltgrid/issues/535) / related trust-boundary work and records the outstanding hosted fork gate under [B-FORK](../../../development/completion/BLOCKERS.md).

## Static policy

All 12 tracked workflows declare top-level `permissions: contents: read`. None use `permissions: write-all`. The only `secrets.*` reference in workflow YAML is `secrets.GITHUB_TOKEN` in Security Scanning (Gitleaks). Job-level `security-events: write` remains on CodeQL analysis and on the release coordinator's CodeQL call so SARIF upload can succeed.

`python3 tests/infrastructure/verify-workflow-fork-isolation.py -v` passed for all 12 workflow files. `actionlint` 1.7.12 reported no findings on `.github/workflows/*.yml`.

## Hosted fork gate (external)

Static checks do not prove organization fork-secret isolation. [B-FORK](../../../development/completion/BLOCKERS.md) / [#535](https://github.com/Suthankan1/voltgrid/issues/535) still require an authorized hosted fork PR with a dedicated fixture and evidence that privileged secrets stay unavailable. This Batch 004 delivery does not claim that external evidence and does not close #535.

## Disposition

No workflow permission change was required. Least-privilege defaults already match the static policy. Owner-hosted fork isolation remains open.

## Tip CI note (2026-12-04)

After the owner merged earlier Batch 004 PRs onto `main`, tip `63edb26f32fc1bd3a6b40232e0adc302ae47d332` hit a release-scope failure: `release-pr-scope.py` received a stale `pull_request.base.sha` (`bd1e0c66…`) that was absent from the shallow `fetch-depth: 2` checkout of the current merge commit. This is a CI race under rapid main movement, not a permissions regression. This commit re-triggers tip verification against the current base.

