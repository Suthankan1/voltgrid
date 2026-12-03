# CI-010 workflow trust boundaries and least privilege

Audited baseline `e23906f64fc64a728f42ad6914b48d8a8ec6e3fc`. [CI-010 #535](https://github.com/Suthankan1/voltgrid/issues/535) builds on the [workflow inventory](../CI-001-workflow-inventory.md) and the [VG-206 static review](../../verification/vg-206/06-hosted-fork-isolation-and-release-provenance.md).

## Trust boundaries

| Boundary | Verified source and repository configuration |
| --- | --- |
| Event and checkout | All twelve workflows accept ordinary `pull_request` events. The workflows using push, schedule and manual dispatch are mapped in the inventory. No workflow uses `pull_request_target` or `workflow_run`, and there are no deploy jobs. Checkout follows the event revision. The security jobs and CodeQL analysis explicitly disable Git credential persistence. |
| Shell input | The branch-name job reads the branch from the GitHub-provided environment and passes it as a quoted argument. Release scope transfers the base SHA through an environment field. No workflow directly interpolates contributor-authored PR titles, bodies or comments into a shell command. |
| Credentials | The only explicit Actions secret reference is the job-scoped automatic `GITHUB_TOKEN` passed to Gitleaks. No reusable workflow inherits secrets. This patch disables Gitleaks PR commenting and preserves its report artifact and summary. The pinned action documents these as independent options. |
| Artifact consumers | Operator browser jobs and release identity consume the Operator build from their own workflow run. No download targets another repository, PR, run ID or token. The upload jobs preserve test reports, verification evidence and isolated scan outputs. No deployment job consumes these artifacts. |
| Cache consumers | Maven and Wrapper, pnpm, Playwright, Next.js and Trivy caches support builds, scans and isolated tests. Cache definitions remain in the workflow inventory. GitHub cache access is ref-scoped, including the PR merge ref for caches created by a PR run. No workflow consumes these caches for signing, publishing or deployment. |
| Deployment and OIDC | No configured job references a GitHub environment or requests `id-token: write`. No deploy, signing or cloud credential step is present. GitHub lists only an unreferenced `copilot` environment. |
| Repository defaults | GitHub reports public visibility, default workflow token permissions of read, workflow PR approval disabled and first-time contributor run approval. The private-repository fork settings endpoint returned HTTP 422 for this public repository. The API reported zero forks at audit time. |

[GitHub fork workflow behavior](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#workflows-in-forked-repositories) · [GitHub cache scope restrictions](https://docs.github.com/en/actions/reference/workflows-and-actions/dependency-caching#restrictions-for-accessing-a-cache) · [Pinned Gitleaks documentation](https://github.com/gitleaks/gitleaks-action/blob/ff98106e4c7b2bc287b24eaf42907196329070c7/README.md)

## Effective permissions after the change

| Workflow or job | Requested access |
| --- | --- |
| Authorization Flow, Authorization Service, Branch naming, Driver Web, Local Observability, Operations Service, Operator Web, Station Service and Terraform workflows | `contents: read` |
| [Security Scanning](../../../../.github/workflows/security-scan.yml), Gitleaks, frontend SCA, Terraform IaC and backend SCA/SBOM | `contents: read`. The generic `security-events: write` grant is removed. Trivy and CycloneDX continue producing their existing output. |
| [CodeQL Analysis](../../../../.github/workflows/codeql.yml) | Workflow default `contents: read`. The analysis job retains `contents: read` and `security-events: write` to publish analysis results. |
| [Release candidate verification](../../../../.github/workflows/release-candidate.yml) | Default `contents: read`, including its Security Scanning call. Its CodeQL call retains `security-events: write` with `contents: read` so the analysis job can publish. |

The existing [static isolation checker](../../../../tests/infrastructure/verify-workflow-fork-isolation.py) previously missed block permission entries with leading indentation. It now detects indented write grants and broad `write-all` grants. A local structured YAML check also verified the exact defaults and job-level exceptions in all twelve workflow files, the permitted triggers, absence of secret inheritance, and same-run artifact downloads.

Seven synthetic static fixtures passed. Two accepted read-only and CodeQL analysis declarations. Five rejected an unauthorized indented write, `write-all`, identity-token write, a privileged PR trigger and a non-token secret reference. The branch-name and release-gate suites passed all twelve existing fixtures. Scoped actionlint passed with shell integration disabled, as in the workflow inventory.

## Hosted proof and limits

The delivery PR is a same-repository PR. Its full run exercises the native and reused CodeQL and security jobs under the proposed definitions. The public fork approval setting is repository configuration evidence. No independent contributor identity was available for a hosted fork exercise, and no canary secret or credential-access probe was run. No repository settings, environments or fork permissions were changed. A separately authorized, controlled fork verification remains necessary for hosted fork acceptance. Keep #535 open until that evidence and independent review are recorded. Production provenance and owner enforcement remain separately tracked.
