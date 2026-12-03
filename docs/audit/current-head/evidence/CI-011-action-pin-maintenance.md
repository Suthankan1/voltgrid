# CI-011 immutable Action pins and update cadence

Audited baseline `b67ca14a9a5405c48a5b7064c03e9f2d207af4fb`. [CI-011 #536](https://github.com/Suthankan1/voltgrid/issues/536) verifies the existing executable pins and adds maintenance. The [workflow inventory](../CI-001-workflow-inventory.md) maps each Action to its consuming jobs. Its annotations reflect that earlier audit baseline.

## Verified direct Action references

The twelve workflow files contain 84 external Action occurrences across ten Action paths, backed by nine upstream repositories. All were already on full 40-character commit SHAs. Ten reusable calls use repository-relative workflow paths on the caller's revision. No tracked composite definitions, `docker://` Action references or deployment jobs are present. The release scripts do not introduce additional Action references.

Each tag was queried from the named upstream repository using terminal Git, peeling annotated tags to the commit. Each returned commit matches the repository workflow pin. Routine jobs use the permission matrix in [CI-010](CI-010-workflow-trust-boundary.md). The table describes the jobs' requested repository access and the Actions services they use.

| Action reference | Upstream release and commit | Purpose and access |
| --- | --- | --- |
| `actions/cache` | [v4.2.3](https://github.com/actions/cache/releases/tag/v4.2.3) · `5a3ec84eff668545956fd18022155c47e93e2684` | Restore or save runner caches. Consuming jobs use existing cache service access and their own repository token scopes. |
| `actions/checkout` | [v4.2.2](https://github.com/actions/checkout/releases/tag/v4.2.2) · `11bd71901bbe5b1630ceea73d27597364c9af683` | Check out event or release candidate source. Repository contents read access. |
| `actions/download-artifact` | [v4.2.1](https://github.com/actions/download-artifact/releases/tag/v4.2.1) · `95815c38cf2ff2164869cbab79da8d1f422bc89e` | Retrieve the Operator build in the same run through the artifact service. No cross-run token configured. |
| `actions/setup-java` | [v4.7.0](https://github.com/actions/setup-java/releases/tag/v4.7.0) · `3a4f6e1af504cf6a31855fa899c6aa5355ba6c12` | Install Temurin and use Maven dependency caches. No repository write grant. |
| `actions/setup-node` | [v4.2.0](https://github.com/actions/setup-node/releases/tag/v4.2.0) · `1d0ff469b7ec7b3cb9d8673fde0c81c44821de2a` | Install Node for browser, application and audit jobs. No repository write grant. |
| `actions/upload-artifact` | [v4.6.2](https://github.com/actions/upload-artifact/releases/tag/v4.6.2) · `ea165f8d65b6e75b540449e92b4886f43607fa02` | Upload test, image scan, build and verification results via the current run's artifact service. |
| `github/codeql-action/init`, `github/codeql-action/analyze` | [v3.39.5](https://github.com/github/codeql-action/releases/tag/v3.39.5) · `74c1aea9df7c0f02e9b7bfe4a8935abf2e5e3aa6` | Initialize and publish code analysis. The CodeQL analysis job and reusable caller retain their existing security-event publishing grant. |
| `gitleaks/gitleaks-action` | [v2.3.9](https://github.com/gitleaks/gitleaks-action/releases/tag/v2.3.9) · `ff98106e4c7b2bc287b24eaf42907196329070c7` | Scan Git history with the automatic read-only contents token. Optional PR commenting is disabled and findings remain in the existing output. |
| `hashicorp/setup-terraform` | [v4.0.1](https://github.com/hashicorp/setup-terraform/releases/tag/v4.0.1) · `dfe3c3f87815947d99a8997f908cb6525fc44e9e` | Install Terraform for formatting, validation and offline tests. No deployment or identity token grant. |

The `actions/*` and `github/codeql-action/*` references are GitHub-maintained. Gitleaks and HashiCorp are third-party. Upload Artifact and Gitleaks previously had older version comments, so their annotations now match the retained SHAs. CodeQL now shows the exact v3 release. All executable Action pins, job and check names, workflow permissions, triggers and artifact inputs retain their prior values.

The release and security jobs also run Trivy through Docker. The registry's `aquasec/trivy:0.76.2` manifest resolves to the existing index digest `sha256:8f6bb947dbc528902e11f2f5be52f7b519f6a39d5d148f41166f2040499768fb`. [Runtime image builds](../../../../.github/workflows/release-candidate.yml) use service Dockerfiles with a digest-pinned Maven builder; the `eclipse-temurin:25-jre-noble` runtime base remains tag-addressed. Container base-image updates and npm/Maven dependency upgrades are outside this Action update schedule.

## Maintenance

No tracked Dependabot or Renovate configuration was present at the baseline. [Dependabot configuration](../../../../.github/dependabot.yml) now schedules weekly scans of the root `github-actions` ecosystem and permits one open version-update PR at a time. Its configuration does not change security-update limits, repository rules or merge permissions. Updates go through the usual PR review and full release CI. [Dependabot configuration options](https://docs.github.com/en/code-security/dependabot/working-with-dependabot/dependabot-options-reference)

Review the proposed tag against the owning upstream repository and record the full resulting commit and exact release comment. For runtime or major updates, check the upstream release notes, runner/runtime support, permission changes and required-check behavior before approval. CodeQL v3 and Node 20-targeted Action deprecation notices remain upgrade review work. This change keeps the already-tested releases and validates executable workflow equivalence with parsed YAML. Dependabot scheduling is configured here; actual updater execution is observable after default-branch activation.
