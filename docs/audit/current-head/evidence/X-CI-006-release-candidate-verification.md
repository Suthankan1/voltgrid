# X-CI-006 full release-candidate verification

Current baseline `62dd739922c7573ddd9593e72df1eb50d81271af` (Batch 004 / 05 tip). This Batch 004 refresh is evidence for [X-CI-006 #553](https://github.com/Suthankan1/voltgrid/issues/553). It credits [CI-008 #534](https://github.com/Suthankan1/voltgrid/issues/534) / [PR #1138](https://github.com/Suthankan1/voltgrid/pull/1138), original release delivery [#509](https://github.com/Suthankan1/voltgrid/pull/509) / [#510](https://github.com/Suthankan1/voltgrid/pull/510), and the [CI-008 evidence](CI-008-release-candidate-verification.md). Ledger disposition remains ALREADY_VERIFIED.

## Explicit suite reporting

[Release candidate verification](../../../../.github/workflows/release-candidate.yml) always writes `verification.json` with `sha`, run URL, attempt, mode, scope result, and a suite map of every coordinator job except `scope`. The [jq verifier](../../../../.github/scripts/verify-release-result.jq) requires the exact 15-suite key set. Full mode demands success for every suite. Documentation mode demands success for `codeql` and `security` and explicit `skipped` for the other 13 suites. Failures, cancellations, missing keys, and unexpected skips fail the aggregate.

Path filters on native workflows therefore cannot silently omit modules from a full release: the coordinator calls the ten reusable workflows whenever mode is `full`.

## Exact SHA evidence

| Mode | Artifact SHA | Hosted run | Suite outcomes |
| --- | --- | --- | --- |
| Full | `66c2aa9315a040bc1afb63c2103519b0782cb406` | [47060102340](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340) | All 15 suites `success` |
| Documentation | merge checkout `76f5a0d32cea80527dcce1aed95976c2baa64e32` for tip `660d8e64…` | [47264435728](https://github.com/Suthankan1/voltgrid/actions/runs/47264435728) | `codeql`/`security` `success`; 13 other suites explicitly `skipped` |

Both downloaded artifacts passed `jq -e -f .github/scripts/verify-release-result.jq` on this tree. `python3 tests/infrastructure/test-release-gate.py -v` passed 8/8, including cancellation and documentation-masking negatives.

## Disposition

No workflow change was required. Owner ruleset adoption of the full technical check name set remains B-GOV. Hardware, commercial activation, and production session restore remain outside the release aggregate.
