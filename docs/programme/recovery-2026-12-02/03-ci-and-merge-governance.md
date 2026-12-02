# 03 — CI failures and merge governance

## 1. Observed CI snapshot

The latest 100 workflow runs at the baseline SHA reported 8,106 total historical runs in GitHub's run collection.

Within that latest 100:

- 15 Operator Web CI pull-request runs failed.
- 1 CodeQL Analysis pull-request run failed.
- 16 main push runs were cancelled for Operator Web CI.
- 16 main push runs were cancelled for CodeQL Analysis.
- 16 main push runs were cancelled for Security Scanning.
- The three workflows on the final main SHA succeeded.

The counts are a rolling sample, not a lifetime failure rate.

## 2. Confirmed Operator Web browser failure

Run [#46875596714](https://github.com/Suthankan1/voltgrid/actions/runs/46875596714), on branch `feat/enr-03-solar-bess-ui`, failed in the `test` job. The cross-browser job was skipped.

The Playwright run reported:

- 36 tests passed.
- 4 tests failed.

The failing tests included:

- `e2e/attention-diagnostics-help.spec.ts`: navigation and destination coverage.
- `e2e/operator.spec.ts`: operations navigation, cursor pagination and failure state.
- `e2e/shell.spec.ts`: desktop sidebar hierarchy and collapse toggle.
- `e2e/shell.spec.ts`: route compatibility and navigation.

The sidebar toggle and Diagnostics link were found, visible and enabled, but Playwright repeatedly reported them outside the viewport. One failure timed out after 30 seconds.

A second run, [#46875552210](https://github.com/Suthankan1/voltgrid/actions/runs/46875552210), on branch `feat/pay-01-tariff-ui`, had the same four failing browser tests and 36 passing tests.

Required remediation:

1. Download and inspect the traces.
2. Reproduce the exact viewport and route state.
3. Identify the CSS/layout/overflow/scroll container cause.
4. Correct the layout or navigation behavior.
5. Preserve keyboard and screen-reader behavior.
6. Run the complete Operator Web browser suite.
7. Run the cross-browser suite.
8. Verify the same paths at narrow/mobile and desktop breakpoints.
9. Add a regression assertion if the current tests do not catch the root cause.

Do not fix these tests by using `force: true`, hiding the navigation item, removing assertions or arbitrarily increasing timeouts.

## 3. Confirmed CodeQL dependency-resolution failure

Run [#46875465045](https://github.com/Suthankan1/voltgrid/actions/runs/46875465045) failed in the Java/Kotlin analysis job while executing Maven compilation.

Maven Central returned:

`429 Too Many Requests`

for:

`org.springframework.boot:spring-boot-maven-plugin:4.1.3`

This is a transient dependency resolution/rate-limit failure. It is not evidence of a Java source defect.

Required actions:

- Review Maven dependency caching.
- Review retry/backoff behavior.
- Avoid concurrent duplicate downloads where practical.
- Ensure cache keys include the Maven wrapper and POM dependency state.
- Preserve a real failure when compilation or tests fail.
- Do not silently skip Java extraction in CodeQL.

## 4. Main-branch cancellation pattern

The three workflow families each had 16 cancelled main push runs in the inspected latest 100 runs.

Inspect every workflow's `concurrency` configuration. A policy that cancels earlier main-branch verification on every new push can leave intermediate main commits without a completed result.

Recommended policy:

- PR branch runs may cancel superseded runs for the same PR/head.
- Main verification must be tied to immutable commit SHA and should not be cancelled merely because another commit arrives.
- Release-candidate runs must never be silently superseded.
- Scheduled scans should have their own concurrency group.
- Cancellation must be recorded as incomplete verification, not a pass.

## 5. Branch protection is a release blocker

At the baseline:

- `main.protected` was false.
- The repository rulesets endpoint returned `[]`.

The owner must enable appropriate protection/rulesets. The documentation PR must not change repository settings.

Recommended required checks after workflow audit:

- Backend unit/integration test aggregate.
- Operator Web lint/typecheck/build/browser tests.
- Driver Web lint/typecheck/build/browser tests.
- Security scanning and secret scanning.
- Terraform format/validate/plan-only.
- Full release-candidate integration verification.

Required checks must be stable, named consistently and actually execute against the PR head SHA.

## 6. Driver Web CI gap to investigate

The previously inspected `.github/workflows/driver-web-ci.yml` ran the package's test command only.

The audit agent must verify the current workflow and package scripts. If still true, add explicit tasks for:

- Frozen package installation.
- Unit tests.
- Lint.
- TypeScript checking.
- Production build.
- Playwright E2E.
- Accessibility.
- Responsive/mobile flows.
- Dependency/security checks.

## 7. Full-repository verification policy

Path-filtered workflows are useful for efficient PR feedback but cannot be the only release gate.

A release-candidate workflow must run all relevant modules against one immutable SHA:

- Authorization Service.
- Station Service.
- Operations Service.
- Operator Web.
- Driver Web.
- Shared contracts.
- PostgreSQL/Flyway integration.
- Kafka/outbox integration.
- OCPP simulator and protocol tests.
- Cross-service authentication/authorization.
- Terraform validation and security scans.

Record the exact SHA, workflow IDs, job outcomes and skipped jobs. A skipped job is not a passing job.

## 8. Action list

- CI-001: Inventory all workflows, triggers, filters, permissions and concurrency.
- CI-002: Build a historical failure register with root causes.
- CI-003: Reconcile merge timestamps against final required-check completion.
- CI-004: Fix the Operator Web viewport/navigation regression.
- CI-005: Harden Maven cache/retry behavior without masking failures.
- CI-006: Correct main-branch cancellation policy.
- CI-007: Add Driver Web quality gates.
- CI-008: Add a full release-candidate workflow.
- CI-009: Establish required-check naming and branch-protection plan.
- CI-010: Verify fork PR secret isolation and least-privilege workflow permissions.
- CI-011: Pin third-party Actions to reviewed immutable SHAs and schedule upgrades.
- CI-012: Record test artifacts, Playwright traces and failure summaries for diagnosis.

All implementation remains gated on the completed audit and owner approval.
