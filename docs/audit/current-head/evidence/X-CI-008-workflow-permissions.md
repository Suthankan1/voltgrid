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

On PR head `63edb26f`, the [release scope job](https://github.com/Suthankan1/voltgrid/actions/runs/47266477478/job/144818211417) received event base `bd1e0c66` while its merge checkout used base `9c9c952f`. The depth-two checkout lacked the event base, so the diff failed before classification. After syncing the PR with `main` at `78a48b18`, the [scope job on `d426f950`](https://github.com/Suthankan1/voltgrid/actions/runs/47266885827/job/144819595850) passed.
