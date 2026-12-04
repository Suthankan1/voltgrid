# CI-001 workflow inventory

Source baseline `bd1e0c668953637b5517f655aa2cf12d7ac0994e` on 2026-12-04 (Batch 003 tip / Batch 004 start). This inventory covers all 12 tracked workflows under `.github/workflows/`, 40 YAML job definitions (including 10 reusable calls), 96 `uses:` lines (86 external Action pins and 10 local reusable workflow calls), 10 distinct external Action paths, and 9 distinct external Action repositories (`github/codeql-action/init` and `github/codeql-action/analyze` share one repository). Matrix entries expand into separate checks. Earlier CI-001 evidence at `ccc80cf472303611dcec12e10d5220ec74e1c3a6` remains historical. This refresh incorporates least-privilege work from [#1139](https://github.com/Suthankan1/voltgrid/pull/1139), immutable-pin review from [#1140](https://github.com/Suthankan1/voltgrid/pull/1140), and artifact changes from [#1142](https://github.com/Suthankan1/voltgrid/pull/1142). [Immutable workflow source](https://github.com/Suthankan1/voltgrid/tree/bd1e0c668953637b5517f655aa2cf12d7ac0994e/.github/workflows) · [Task #528](https://github.com/Suthankan1/voltgrid/issues/528) · [X-CI-001 #548](https://github.com/Suthankan1/voltgrid/issues/548) · [Canonical parent #64](https://github.com/Suthankan1/voltgrid/issues/64)

## Triggers, permissions and concurrency

A PR branch filter applies to the base branch. Unlisted filters are absent. Each of the ten configured concurrency keys consists of the listed prefix, `github.workflow`, and `github.event.pull_request.number || github.run_id`, separated by hyphens. The caller workflow name keeps the native and release runs in different groups. Only a PR event enables cancellation of in-progress work in the same group. Other events use distinct run IDs, including the Monday UTC schedules, so new pushes and schedules do not supersede older revisions. Release and branch naming define no workflow concurrency group. No job defines a separate group.

The only explicit secret reference is the built-in `GITHUB_TOKEN` for Gitleaks. Reusable calls have neither declared secret inputs nor `secrets: inherit`. There are no environment assignments, self-hosted runners, OIDC identity-token grants, cloud credential actions, deployment jobs, or `pull_request_target`, `workflow_run`, or `merge_group` triggers in this tree. GitHub listed one repository environment, `copilot`, which these workflows do not reference. The Operator and release membership fixtures mint or load local test credentials. The declared permissions and environment use are source observations. Hosted fork-isolation acceptance is tracked in #535.

| Workflow | Direct events and branches | Paths for push and PR | Reusable call | Permissions | Concurrency prefix |
| --- | --- | --- | --- | --- | --- |
| [Authorization Flow E2E](../../../.github/workflows/authorization-flow-e2e.yml) · `authorization-flow-e2e.yml` | `workflow_dispatch`, `push` `main`, `pull_request` `main` | `integration-tests/authorization-flow/**`, `services/station-service/**`, `services/authorization-service/**`, `contracts/authorization/**`, `.github/workflows/authorization-flow-e2e.yml` | Yes | `contents: read` | `authorization-flow-e2e` |
| [Authorization Service CI](../../../.github/workflows/authorization-service-ci.yml) · `authorization-service-ci.yml` | `workflow_dispatch`, `push` `main`, `pull_request` `main` | `services/authorization-service/**`, `contracts/authorization/**`, `.github/workflows/authorization-service-ci.yml` | Yes | `contents: read` | `authorization-service-ci` |
| [Branch naming](../../../.github/workflows/branch-name.yml) · `branch-name.yml` | `pull_request`, `push` `**`, `workflow_dispatch` | — | — | `contents: read` | — |
| [CodeQL Analysis](../../../.github/workflows/codeql.yml) · `codeql.yml` | `workflow_dispatch`, `push` `main`, `pull_request` `main`, `schedule` `0 6 * * 1` | — | Yes | `contents: read`, `security-events: write` | `codeql` |
| [Driver Web CI](../../../.github/workflows/driver-web-ci.yml) · `driver-web-ci.yml` | `workflow_dispatch`, `push` `main`, `pull_request` `main` | `apps/driver-web/**`, `apps/shared-auth/**`, `.github/workflows/driver-web-ci.yml` | Yes | `contents: read` | `driver-web` |
| [Local Observability CI](../../../.github/workflows/local-observability-ci.yml) · `local-observability-ci.yml` | `workflow_dispatch`, `pull_request` `main`, `push` `main` | `observability/local/**`, `tests/infrastructure/verify-local-observability-ports.py`, `tests/infrastructure/verify-alert-paging-ownership-inventory.py`, `tests/infrastructure/verify-sli-candidate-inventory.py`, `.github/workflows/local-observability-ci.yml` | Yes | `contents: read` | `local-observability-ci` |
| [Operations Service CI](../../../.github/workflows/operations-service.yml) · `operations-service.yml` | `workflow_dispatch`, `push` `main`, `pull_request` `main` | `services/operations-service/**`, `.github/workflows/operations-service.yml` | Yes | `contents: read` | `operations-service` |
| [Operator Web CI](../../../.github/workflows/operator-web-ci.yml) · `operator-web-ci.yml` | `workflow_dispatch`, `push` `main`, `pull_request` `main` | `apps/operator-web/**`, `apps/shared-auth/**`, `.github/workflows/operator-web-ci.yml`, `compose.oidc-test.yaml`, `integration-tests/oidc/**` | Yes | `contents: read` | `operator-web` |
| [Release candidate verification](../../../.github/workflows/release-candidate.yml) · `release-candidate.yml` | `workflow_dispatch`, `pull_request` `main` | — | — | `contents: read` | — |
| [Security Scanning](../../../.github/workflows/security-scan.yml) · `security-scan.yml` | `workflow_dispatch`, `push` `main`, `pull_request` `main`, `schedule` `0 4 * * 1` | — | Yes | `contents: read` | `security-scan` |
| [Station Service CI](../../../.github/workflows/station-service-ci.yml) · `station-service-ci.yml` | `workflow_dispatch`, `push` `main`, `pull_request` `main` | `services/station-service/**`, `contracts/authorization/**`, `.github/workflows/station-service-ci.yml` | Yes | `contents: read` | `station-service-ci` |
| [Terraform configuration](../../../.github/workflows/terraform-ci.yml) · `terraform-ci.yml` | `workflow_dispatch`, `pull_request` `main`, `push` `main` | `infrastructure/terraform/**`, `.github/workflows/terraform-ci.yml` | Yes | `contents: read` | `terraform-ci` |

## Job definitions

Names are the declared check names before matrix expansion. A reusable call adds its caller job ID and ` / ` before the called check name when its jobs run. An unnamed job uses its ID. Reusable callers have no runner of their own. All executable rows use `ubuntu-latest`. “Default” indicates that the job leaves the timeout to GitHub Actions.

| Workflow file | Job ID | Displayed name or called file | Needs | Minutes | Permission override | Matrix |
| --- | --- | --- | --- | --- | --- | --- |
| `authorization-flow-e2e.yml` | `authorization-flow-e2e` | `Authorization Flow E2E` | — | 15 | — | — |
| `authorization-service-ci.yml` | `build` | `Build and Test` | — | 15 | — | — |
| `branch-name.yml` | `validate` | `Validate branch name` | — | 3 | — | — |
| `codeql.yml` | `analyze` | `Analyze (${{ matrix.language }})` | — | 25 | `contents: read`, `security-events: write` | java-kotlin/manual, javascript-typescript/none |
| `driver-web-ci.yml` | `test` | `test` | — | 15 | — | — |
| `local-observability-ci.yml` | `verify-port-bindings` | `verify-port-bindings` | — | 5 | — | — |
| `operations-service.yml` | `unit` | `Unit Tests` | — | 10 | — | — |
| `operations-service.yml` | `it` | `Integration Tests` | — | 15 | — | shard=1/2, shards=2 |
| `operations-service.yml` | `test` | `Test Operations Service` | `unit`, `it` | Default | — | — |
| `operator-web-ci.yml` | `static` | `Static & Unit Tests` | — | 10 | — | — |
| `operator-web-ci.yml` | `build` | `Production Build` | — | 10 | — | — |
| `operator-web-ci.yml` | `e2e-session-lifecycle` | `E2E (Chromium Session Lifecycle)` | `build` | 10 | — | — |
| `operator-web-ci.yml` | `e2e-chromium` | `E2E Chromium (Shard ${{ matrix.shard }}/${{ matrix.shards }})` | `build` | 10 | — | shard=1/2/3, shards=3 |
| `operator-web-ci.yml` | `cross-browser` | `Cross-Browser (${{ matrix.browser }})` | `build` | 10 | — | browser=firefox/webkit |
| `operator-web-ci.yml` | `test` | `test` | `static`, `build`, `e2e-session-lifecycle`, `e2e-chromium`, `cross-browser` | Default | — | — |
| `release-candidate.yml` | `scope` | `Determine release verification scope` | — | Default | — | — |
| `release-candidate.yml` | `authorization` | `./.github/workflows/authorization-service-ci.yml` | `scope` | Inherited from called jobs | — | — |
| `release-candidate.yml` | `station` | `./.github/workflows/station-service-ci.yml` | `scope` | Inherited from called jobs | — | — |
| `release-candidate.yml` | `operations` | `./.github/workflows/operations-service.yml` | `scope` | Inherited from called jobs | — | — |
| `release-candidate.yml` | `authorization-flow` | `./.github/workflows/authorization-flow-e2e.yml` | `scope` | Inherited from called jobs | — | — |
| `release-candidate.yml` | `operator` | `./.github/workflows/operator-web-ci.yml` | `scope` | Inherited from called jobs | — | — |
| `release-candidate.yml` | `driver` | `./.github/workflows/driver-web-ci.yml` | `scope` | Inherited from called jobs | — | — |
| `release-candidate.yml` | `identity` | `Verify cross-service membership revocation` | `scope`, `operator` | 30 | — | — |
| `release-candidate.yml` | `terraform` | `./.github/workflows/terraform-ci.yml` | `scope` | Inherited from called jobs | — | — |
| `release-candidate.yml` | `observability` | `./.github/workflows/local-observability-ci.yml` | `scope` | Inherited from called jobs | — | — |
| `release-candidate.yml` | `security` | `./.github/workflows/security-scan.yml` | — | Inherited from called jobs | `contents: read`, `security-events: write` | — |
| `release-candidate.yml` | `codeql` | `./.github/workflows/codeql.yml` | — | Inherited from called jobs | `contents: read`, `security-events: write` | — |
| `release-candidate.yml` | `image-scan` | `Scan ${{ matrix.service }} runtime image` | `scope` | 40 | — | service=authorization/operations/station |
| `release-candidate.yml` | `restore` | `Restore Station and Authorization databases` | `scope` | 12 | — | — |
| `release-candidate.yml` | `browser-sessions` | `Verify PostgreSQL browser sessions across BFF processes` | `scope` | 15 | — | — |
| `release-candidate.yml` | `telemetry` | `Check Prometheus discovery of the local Alertmanager` | `scope` | 8 | — | — |
| `release-candidate.yml` | `result` | `Release candidate result` | `scope`, `authorization`, `station`, `operations`, `authorization-flow`, `operator`, `driver`, `identity`, `terraform`, `observability`, `security`, `codeql`, `image-scan`, `restore`, `browser-sessions`, `telemetry` | Default | — | — |
| `security-scan.yml` | `gitleaks` | `Secret Scanning (Gitleaks)` | — | 10 | — | — |
| `security-scan.yml` | `sca-frontend` | `Frontend SCA (pnpm audit)` | — | 10 | — | — |
| `security-scan.yml` | `terraform-iac` | `Terraform IaC (Trivy)` | — | 10 | `contents: read` | — |
| `security-scan.yml` | `sca-and-sbom-backend` | `Backend SBOM & SCA (CycloneDX)` | — | 15 | `contents: read` | — |
| `station-service-ci.yml` | `unit` | `Unit Tests` | — | 10 | — | — |
| `station-service-ci.yml` | `it` | `Integration Tests` | — | 15 | — | shard=1/2/3/4, shards=4 |
| `station-service-ci.yml` | `build` | `Build and Test` | `unit`, `it` | Default | — | — |
| `terraform-ci.yml` | `validate` | `Validate and test offline plans` | — | 10 | — | — |

## Action use by job

| Workflow file | Job ID | Action aliases |
| --- | --- | --- |
| `authorization-flow-e2e.yml` | `authorization-flow-e2e` | checkout, Java, cache, upload |
| `authorization-service-ci.yml` | `build` | checkout, Java, cache, upload |
| `branch-name.yml` | `validate` | checkout |
| `codeql.yml` | `analyze` | checkout, Java, CodeQL init, cache, CodeQL analyze |
| `driver-web-ci.yml` | `test` | checkout, Node, cache, upload |
| `local-observability-ci.yml` | `verify-port-bindings` | checkout |
| `operations-service.yml` | `unit` | checkout, Java, cache, upload |
| `operations-service.yml` | `it` | checkout, Java, cache, upload |
| `operator-web-ci.yml` | `static` | checkout, Node, cache |
| `operator-web-ci.yml` | `build` | checkout, Node, cache, upload |
| `operator-web-ci.yml` | `e2e-session-lifecycle` | checkout, Node, cache, download, upload |
| `operator-web-ci.yml` | `e2e-chromium` | checkout, Node, cache, download, upload |
| `operator-web-ci.yml` | `cross-browser` | checkout, Node, cache, download, upload |
| `release-candidate.yml` | `scope` | checkout |
| `release-candidate.yml` | `identity` | checkout, Node, download |
| `release-candidate.yml` | `image-scan` | checkout, upload |
| `release-candidate.yml` | `restore` | checkout |
| `release-candidate.yml` | `browser-sessions` | checkout, Node |
| `release-candidate.yml` | `telemetry` | checkout |
| `release-candidate.yml` | `result` | checkout, upload |
| `security-scan.yml` | `gitleaks` | checkout, Gitleaks |
| `security-scan.yml` | `sca-frontend` | checkout, Node |
| `security-scan.yml` | `terraform-iac` | checkout |
| `security-scan.yml` | `sca-and-sbom-backend` | checkout, Java, cache, upload |
| `station-service-ci.yml` | `unit` | checkout, Java, cache, upload |
| `station-service-ci.yml` | `it` | checkout, Java, cache, upload |
| `terraform-ci.yml` | `validate` | checkout, Terraform |

| Alias | External action | Full revision | Version annotation |
| --- | --- | --- | --- |
| cache | `actions/cache` | `5a3ec84eff668545956fd18022155c47e93e2684` | v4.2.3 |
| checkout | `actions/checkout` | `11bd71901bbe5b1630ceea73d27597364c9af683` | v4.2.2 |
| download | `actions/download-artifact` | `9000827ccba6bdab643e8b6fd33ac0654aef8333` | v8.0.2 |
| Java | `actions/setup-java` | `3a4f6e1af504cf6a31855fa899c6aa5355ba6c12` | v4.7.0 |
| Node | `actions/setup-node` | `1d0ff469b7ec7b3cb9d8673fde0c81c44821de2a` | v4.2.0 |
| upload | `actions/upload-artifact` | `ea165f8d65b6e75b540449e92b4886f43607fa02` | v4.6.1 |
| CodeQL analyze | `github/codeql-action/analyze` | `74c1aea9df7c0f02e9b7bfe4a8935abf2e5e3aa6` | v3.39.5 |
| CodeQL init | `github/codeql-action/init` | `74c1aea9df7c0f02e9b7bfe4a8935abf2e5e3aa6` | v3.39.5 |
| Gitleaks | `gitleaks/gitleaks-action` | `ff98106e4c7b2bc287b24eaf42907196329070c7` | v2.3.9 |
| Terraform | `hashicorp/setup-terraform` | `dfe3c3f87815947d99a8997f908cb6525fc44e9e` | v4.0.1 |

The `actions/*` and `github/codeql-action/*` entries are GitHub-maintained. Gitleaks and HashiCorp are third-party. Ten calls use local workflow paths and run from the caller's revision. There are no tracked composite actions or `docker://` Action references. The release image scan and backend and IaC security jobs invoke `aquasec/trivy@sha256:8f6bb947dbc528902e11f2f5be52f7b519f6a39d5d148f41166f2040499768fb` (annotated 0.76.2 in Security Scanning) through Docker. Every third-party `uses:` reference is a full 40-character commit SHA. The Action table records checked-in annotations. Weekly GitHub Actions Dependabot is configured in `.github/dependabot.yml` with `open-pull-requests-limit: 1`. Upstream tag provenance and controlled updates remain tracked in #536 / X-CI-009 #556.

## Build inputs, caches and artifacts

| Workflow or job | Execution inputs and source paths | Cache configuration | Artifacts and consumers |
| --- | --- | --- | --- |
| Authorization Service | Temurin 25, service POM and Maven Wrapper, shared `contracts/authorization` protocol; Maven service tests | Maven from POM, `.mvn/**`, and `mvnw`; wrapper from wrapper properties, service and shared prefix fallback | Release-only test count JSON (below) |
| Station Service | Temurin 25, service POM and wrapper, shared authorization contract; Maven `ci-unit` and four `ci-it` shards, including PostgreSQL, Kafka and OCPP simulator tests from the service test tree | Same Maven input pattern with Station-specific wrapper prefix | Release-only test count JSON per unit and shard |
| Operations Service | Temurin 25, service POM and wrapper; Maven `ci-unit` and two `ci-it` shards, including PostgreSQL and Kafka fixtures | Same Maven input pattern with Operations-specific wrapper prefix | Release-only test count JSON per unit and shard |
| Authorization Flow E2E | Temurin 25, Maven and `integration-tests/authorization-flow/pom.xml`. `test-bootstrap-maven.py` checks classification, then `bootstrap-maven.sh` warms the Station/Authorization wrappers before Maven executes the cross-service integration suite | Maven keyed by integration POM; wrapper cache keyed by both service wrapper properties with common wrapper fallback | Release-only test count JSON |
| Operator Web | Node 26 and pnpm 12.4.2 with frozen Operator lockfile plus shared auth. Static job runs unit/lint/typecheck; build produces Next output; browser jobs start local Keycloak via `compose.oidc-test.yaml`, wait for discovery and run Playwright. A dedicated Chromium job covers session lifecycle, while three Chromium shards and Firefox/WebKit cover the rest | pnpm store by lockfile and prefix fallback; `.next/cache` by lockfile plus SHA with lockfile prefix fallback; Playwright cache by browser and lockfile, with OS browser dependencies installed on hits | `operator-web-next` (1 day, excludes `.next/cache`, consumed by three browser job families and release identity from the same run); browser trace, report and test-result paths on failure (7 days) |
| Driver Web | Node 26, pnpm 12.4.2, frozen Driver lockfile, shared auth, unit/lint/typecheck/build, Chromium Playwright and accessibility tests. Driver production audit runs inside the full reusable release job | pnpm store keyed by Driver lockfile, Driver prefix fallback | No explicit workflow upload |
| CodeQL | Java matrix compiles the three service POMs with Temurin 25 then analyzes; JS/TS matrix uses CodeQL no-build | Java only, three POMs for Maven, service wrapper-properties glob for wrapper cache with combined and general prefix fallbacks | Analysis action publishes CodeQL results; no explicit artifact upload |
| Security Scanning | Full Git history for Gitleaks, Operator lockfile and Node 26/pnpm 12.4.2 for SCA, read-only Terraform dev mount for Trivy IaC, Temurin 25 and three POMs for CycloneDX 2.9.1 plus Trivy SBOM scanning | Backend only, Maven keyed by three POMs; wrapper keyed by all wrapper properties; Trivy DB keyed by UTC day and OS, with prefix fallback and DB refresh on a non-exact hit | Backend JSON/XML SBOMs and Trivy JSON in `voltgrid-sboms` (always, 14 days). Gitleaks action manages its own reporting |
| Branch naming | `.github/scripts/validate-branch-name.py` checks PR head branch or current branch; `tests/infrastructure/test-branch-name.py` exercises naming rules | None | None |
| Terraform | Terraform 1.16.3; dev configuration and lockfile. Runs fmt, backend-disabled init with read-only lockfile, validate and Terraform tests | No explicit Actions cache | None |
| Local Observability | Python scripts `tests/infrastructure/verify-local-observability-ports.py`, `verify-alert-paging-ownership-inventory.py` and `verify-sli-candidate-inventory.py` read checked-in Compose/telemetry and ownership inputs | None | None |
| Release `scope` and `result` | `tests/infrastructure/test-release-gate.py`, `.github/scripts/release-pr-scope.py`, `.github/scripts/verify-release-result.jq` and checkout with credentials disabled | None | `release-verification-<sha>` always attempts upload of `verification.json`; also written to the job summary. Includes checkout SHA, run URL, scope and suite conclusions |
| Release `identity` | Node 26, pnpm 12.4.2, Chromium, both frozen web lockfiles and Operator build artifact. `integration-tests/oidc/test-membership-build-retry.py` and `run-membership-lifecycle.sh` drive the local service, Kafka, Keycloak, PostgreSQL and simulator fixtures, including the Driver browser journey. The script uses root, Operator, OIDC and Driver Compose files, fixture SQL and app browser specs, and tears down its dedicated Compose project | No explicit Actions cache | Consumes the Operator build; no explicit upload |
| Release `image-scan` | Builds three local service Dockerfiles, saves local images as runner files, scans the archives with digest-pinned Trivy and exits nonzero for HIGH/CRITICAL results | None | `image-scan-<service>-<sha>` always attempts upload of image ID and Trivy JSON. No registry push |
| Release `restore` | `integration-tests/postgresql-restore/run.sh` runs isolated Docker PostgreSQL migration and restore fixtures for Station and Authorization. `integration-tests/browser-sessions/test-postgres-store.py` verifies the session SQL contract | None | None |
| Release `browser-sessions` | Node 26, pnpm 12.4.2, both frozen web lockfiles and production builds, Chromium, `integration-tests/browser-sessions/test-postgres-runtime.mjs` with isolated PostgreSQL and separate BFF processes | None | None |
| Release `telemetry` | `observability/local` Compose brings up Prometheus and Alertmanager, checks readiness and discovery, then tears down volumes | None | None |

Release Maven jobs use `tests/infrastructure/summarize-release-tests.py` on Surefire/Failsafe output and upload count JSON on failure or success. Their upload steps and the release result upload error if evidence is missing. Evidence with no explicit retention uses repository defaults. The workflow files are the source for literal cache keys and artifact paths. All Compose, restore and alert workloads are local runner fixtures. There is no application deployment or infrastructure apply in the workflow graph. Production session deployment and restore evidence remain under [#520](https://github.com/Suthankan1/voltgrid/issues/520).

## Check applicability and failure propagation

- The [CI-009 plan](../../development/completion/REQUIRED-CHECKS.md) proposes eight unconditional PR contexts. In [PR #1131](https://github.com/Suthankan1/voltgrid/pull/1131), GitHub Actions app `15368` published `Release candidate result`, `Validate branch name`, `Analyze (java-kotlin)`, `Analyze (javascript-typescript)`, `Backend SBOM & SCA (CycloneDX)`, `Frontend SCA (pnpm audit)`, `Secret Scanning (Gitleaks)` and `Terraform IaC (Trivy)`. The last six are native jobs. The release reuse of CodeQL and Security has prefixed check names and also feeds the release aggregate. The release workflow has no push trigger. [Historical hosted documentation candidate](https://github.com/Suthankan1/voltgrid/actions/runs/47061655419)
- On 2026-12-04, active ruleset `28591373` enforces deletion and non-fast-forward protection, pull-request conversation resolution, and six strict status checks from app `15368` (`Analyze (java-kotlin)`, `Analyze (javascript-typescript)`, `Backend SBOM & SCA (CycloneDX)`, `Frontend SCA (pnpm audit)`, `Secret Scanning (Gitleaks)`, `Terraform IaC (Trivy)`). Required approving reviews remain zero. Branch-name validation and the release aggregate are still absent from the enforced set. GitHub issue #527 is closed while [B-GOV](../../development/completion/BLOCKERS.md) remains the evidence gap for independent approval and full required-check enforcement. The path-filtered service, frontend, Terraform and observability checks supply conditional feedback and are unsuitable as unconditional native requirements.
- Station `build`, Operations `test` and Operator `test` run after their dependencies even on failure and check their dependency results for success. Browser jobs require the Operator build. Jobs without an explicit condition rely on GitHub's default success condition, with failed commands failing the job. Matrix strategies in the inventory set `fail-fast: false`.
- Release scope classifies a nonempty docs-only Markdown/CSV diff against the PR base using the checked-out merge tree. A mixed or empty diff and every manual dispatch select full verification. CodeQL and Security are independent of scope. Full-only jobs require a successful full scope, and identity additionally requires Operator success. `result` always evaluates scope and all 15 suite outcomes. The jq verifier rejects missing and extra suites, failed scope, unknown scope, non-success from required suites, or anything other than explicit skips from full-only suites in documentation mode.
- Local X-CI-001 verification on `bd1e0c668953637b5517f655aa2cf12d7ac0994e` enumerated the 12 tracked workflow files against this inventory (mechanical coverage match), counted 40 job definitions, 96 `uses:` lines, 10 distinct external Action paths and 9 distinct external Action repositories, ran branch naming (4 fixtures) and the release gate (8 fixtures), and ran `actionlint` 1.7.12 both with shell integration disabled and with the default shell checks. Both actionlint invocations exited 0 with no diagnostics. Earlier inventories recorded six SC2086 Maven shell diagnostics that are no longer present on this baseline. [Batch 001 closeout](../../development/completion/EVIDENCE.md#batch-001-closeout) and Batch 002/003 evidence remain historical leads for full-release revisions.

## Findings and existing tasks

| Finding | Effect and existing follow-up |
| --- | --- |
| Direct workflow path coverage | Root Compose changes, browser-session fixtures, image and restore scripts can miss some relevant native family runs. An Operator native run covers the OIDC overlay but its filter omits root and Operator Compose files. A change confined to these executable inputs still requests full verification on PRs to main. A main push has no full release trigger. [CI-008 #534](https://github.com/Suthankan1/voltgrid/issues/534) · [CI-006 #532](https://github.com/Suthankan1/voltgrid/issues/532) |
| Observability source filters | The observability ownership and SLI scripts read Java service source outside the native observability filter. Service-only PRs still request the full release suite, which covers these checks. The docs-only branch of the release gate intentionally skips observability. Review native filter coverage in [CI-008 #534](https://github.com/Suthankan1/voltgrid/issues/534). |
| Duplicate work and check names | Filter-matching PRs can run native suites and their release equivalents, with separate run artifacts and potentially overlapping dependency cache use. A branch push and PR can both emit `Validate branch name`. Station and Authorization both declare `Build and Test`. Keep the stable release context and source mapping while reviewing duplication and check timing. [CI-003 #530](https://github.com/Suthankan1/voltgrid/issues/530) · [CI-009 #519](https://github.com/Suthankan1/voltgrid/issues/519) |
| Main and release concurrency | Static review identifies no cross-workflow or cross-PR group collision. PR supersession can still cancel an older candidate for that same PR. Branch naming and release have no top-level cancellation, but called release workflows have same-PR concurrency. A cancelled dependency cannot satisfy the aggregate. Verify adjacent hosted main runs under [CI-006 #532](https://github.com/Suthankan1/voltgrid/issues/532). |
| Token and checkout scope | Security Scanning workflow permissions are `contents: read` only. CodeQL still grants job-level `security-events: write`, and the release caller passes the same override into the CodeQL reusable workflow. Gitleaks and frontend SCA no longer inherit a workflow-level `security-events: write`. Several service and frontend jobs still omit `persist-credentials: false` on checkout. Verify remaining least-privilege and hosted fork isolation under [CI-010 #535](https://github.com/Suthankan1/voltgrid/issues/535) and [X-CI-008 #555](https://github.com/Suthankan1/voltgrid/issues/555). |
| Timeout and dependency maintenance | Station/Operations/Operator aggregate jobs and release scope/result rely on the platform timeout. Long-running work elsewhere has explicit job budgets. All external Actions use full SHA references. Weekly GitHub Actions Dependabot is present; controlled update cadence and pin provenance remain under [CI-011 #536](https://github.com/Suthankan1/voltgrid/issues/536) / [X-CI-009 #556](https://github.com/Suthankan1/voltgrid/issues/556). Aggregate behavior remains under [CI-008 #534](https://github.com/Suthankan1/voltgrid/issues/534) / [X-CI-006 #553](https://github.com/Suthankan1/voltgrid/issues/553). |
| Diagnostics coverage | Driver browser, membership, restore, browser-session and telemetry jobs have no explicit failure artifact, and backend result uploads are count JSON in release mode. Review useful bounded diagnostic retention and trace handling in [CI-012 #537](https://github.com/Suthankan1/voltgrid/issues/537). |
| Deployment evidence | Workflow source establishes runner-local behavior. Production infrastructure authorization, protected deployment and session-store acceptance require separate owner evidence in [#527](https://github.com/Suthankan1/voltgrid/issues/527) and [#520](https://github.com/Suthankan1/voltgrid/issues/520). |
