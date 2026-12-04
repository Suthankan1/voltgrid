# X-CI-009 pin and update Actions verification

Current baseline `63edb26f32fc1bd3a6b40232e0adc302ae47d332` (Batch 004 / 08 tip). This refresh is evidence for [X-CI-009 #556](https://github.com/Suthankan1/voltgrid/issues/556). It credits [CI-011 #536](https://github.com/Suthankan1/voltgrid/issues/536) / [PR #1140](https://github.com/Suthankan1/voltgrid/pull/1140) and aligns with the [CI-001 inventory](../CI-001-workflow-inventory.md).

## Pinning status

Mechanical scan of all 12 tracked workflows:

| Class | Count | Result |
| --- | --- | --- |
| External `uses:` lines | 86 | Every reference is a full 40-character commit SHA with a checked-in version annotation |
| Distinct external Action paths | 10 | `actions/cache`, `actions/checkout`, `actions/download-artifact`, `actions/setup-java`, `actions/setup-node`, `actions/upload-artifact`, `github/codeql-action/init`, `github/codeql-action/analyze`, `gitleaks/gitleaks-action`, `hashicorp/setup-terraform` |
| Distinct external Action repositories | 9 | `codeql-action/init` and `analyze` share one repository |
| Local reusable workflow calls | 10 | Repository-local paths (not third-party Actions) |
| Unpinned third-party Actions | 0 | None |

Docker-invoked Trivy in image-scan/security jobs uses a digest pin (`aquasec/trivy@sha256:…`) rather than a GitHub Action `uses:` line.

## Update cadence

`.github/dependabot.yml` configures `package-ecosystem: github-actions` on a weekly interval with `open-pull-requests-limit: 1`, providing controlled Action update PRs without unattended bulk churn.

`actionlint` 1.7.12 remains clean on this tree. No workflow pin change was required for this reconciliation.

## Limits

Upstream tag-to-SHA provenance review for future Dependabot bumps remains an ongoing owner process. This task does not bump Action SHAs.
