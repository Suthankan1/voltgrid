# CI-012 failure diagnostics

Issue [#537](https://github.com/Suthankan1/voltgrid/issues/537), parent [#64](https://github.com/Suthankan1/voltgrid/issues/64). Baseline `2799111d1f070787026c55e4f08ab75772bd0cb5`. The baseline release saved Maven counts and aggregate evidence, while Driver CI left failures in the run log. Operator browser failure uploads included the entire `test-results` directory. The Operator global setup writes authenticated browser storage to `test-results/operator-auth.json`, and browser traces can record request headers, bodies and cookies. The browser jobs now publish an allowlisted summary. Local Operator runs can still retain traces.

## Artifact coverage

Find the exact checkout in the job's checkout step. The PR checkout may be GitHub's synthetic merge commit. Browser and Maven JSON embeds that SHA. Browser summaries embed the run ID, attempt, job label, status at collection time and browser test outcome. Release JSON embeds the workflow run URL, run attempt and suite outcomes. Use the GitHub job page for the final job conclusion, including cleanup and upload. Artifact names carry their producing attempt. In a failed-job rerun, successful jobs may still have evidence from an earlier attempt, and jobs cancelled before collection may only have runner logs. The Operator production build is a shared input with a stable name and one-day retention.

| Scope | Source and diagnostic evidence | Retention |
|---|---|---|
| Maven unit tests | `authorization-service-ci.yml`, `operations-service.yml`, `station-service-ci.yml`. Native job logs identify cases and failures. Full release archives the existing Surefire/Failsafe suite counts on success and failure. Raw JUnit XML stays on the runner because its properties and streams can contain environment values. | 7 days for release counts |
| Spring and Authorization Flow integration | `station-service-ci.yml`, `operations-service.yml`, `authorization-flow-e2e.yml`. Shard logs preserve framework startup and the assertion, and release counts identify affected suites. Incomplete setup may produce no XML. | 7 days for release counts |
| Frontend unit tests | `driver-web-ci.yml`, `operator-web-ci.yml`. Node's runner logs show failures and totals. The Driver summary records the unit step outcome even if later tests were skipped. | Workflow log retention |
| Playwright | Operator lifecycle, Chromium shards, Firefox and WebKit archive counts. Anonymous Driver archives counts and only the failed-test PNGs. If the browser cannot launch, the log and a summary with null counts remain available. | 7 days |
| Browser accessibility | Driver axe cases and Operator WCAG Chromium cases use their browser jobs' list logs and counts. Failure logs identify the failing accessibility test. | 7 days for counts and eligible Driver PNGs |
| Membership integration | `release-candidate.yml` and `integration-tests/oidc/run-membership-lifecycle.sh`. Failure output records the phase, exit status and service, state, health and exit-code fields before teardown. Readiness messages identify the local interface under test. Journey assertion output stays in the job log. | Workflow log retention |
| OCPP simulator | Station integration shards include simulator suites and their release counts. Station job logs provide simulator assertion and service startup context. | 7 days for release counts |
| Shared-session runtime | `browser-sessions` in `release-candidate.yml`. Node test runner results and isolated PostgreSQL/Keycloak fixture failures stay in the job log. | Workflow log retention |
| PostgreSQL | `restore` in `release-candidate.yml` and the Spring integration shards. Restore comparisons and contract output stay in the job log. Database dumps and fixtures with runtime state stay on the runner. | Workflow log retention, 7 days for release shard counts |
| Release candidate | `release-candidate.yml` always attempts to upload and summarize verification JSON. The existing aggregate still fails for an unsuccessful or missing required suite. | 14 days |
| Security scans | `security-scan.yml`, `codeql.yml` and release `image-scan`. Dependency SBOMs and vulnerability metadata and runtime image ID and vulnerability JSON are archived. Gitleaks/CodeQL report status in their existing check channels. Raw secret-scan output, runtime image archives and environments are outside the artifact paths. | 14 days for SBOMs and image scan metadata |
| Terraform | `terraform-ci.yml` logs offline validation, plans tested with fixtures and pass/fail results. Terraform plans and state can contain values, so they stay on the runner. The release result includes the Terraform job outcome. | Workflow log retention |
| Observability | `local-observability-ci.yml` policy checker logs and release `telemetry` readiness/discovery logs. Release JSON records both outcomes. | Workflow log retention |

Hosted log retention follows repository settings. The Driver screenshots come from local Chromium with no OIDC or Station backend and empty browser storage. The screenshot glob excludes raw JSON, error-context Markdown and session files. Authenticated browser jobs disable CI trace recording and upload no browser files. Browser failure text remains available in the job log. Browser videos would duplicate these diagnostics and are disabled by default.

## Controlled verification

| Check | Command and result |
|---|---|
| Driver unit/build | `pnpm test` 130 passed, zero failed or skipped. `pnpm lint`, `pnpm typecheck`, and `pnpm build` completed. Lint reported one existing warning. |
| Driver browser and accessibility | `pnpm test:e2e --reporter=list,json` passed all 6 desktop/mobile cases. A separate temporary test opened local discovery and triggered one assertion failure. Playwright exited 1 and emitted a valid PNG matching the workflow's exact allowlist. Its Markdown and JSON siblings fell outside that allowlist. The temporary test was removed. |
| Failing unit fixture | A temporary Node test with a deliberately false assertion exited 1. `node --test --test-reporter=tap` reported the failed test name and `fail 1`. |
| Membership startup failure | `python3 integration-tests/oidc/test-membership-build-retry.py -v` passed 6 cases. Injected Station readiness failure exited 17, recorded the startup phase and unhealthy service state, and ran teardown. An application journey failure still propagated exit 3. |
| Safe browser summary | `python3 tests/infrastructure/test-browser-diagnostics.py -v` passed 2 cases with synthetic token and auth-state sentinels and a missing report. The real failed-browser JSON also produced a counts-only summary with one failure. |
| Release result | `python3 tests/infrastructure/test-release-gate.py -v` passed 8 cases, including a failed, cancelled, skipped or missing required suite. |
| Workflow and ledger | `actionlint -shellcheck=`, shellcheck for the changed scripts, `git diff --check` and `python3 docs/development/completion/validate_tracker.py` passed. |

The browser summary and archive run after an unsuccessful test step without changing that step's outcome. The isolated screenshot failure verifies generation and allowlisting locally. The separate hosted workflow below exercises upload and failure propagation. [Historical aggregate failure](https://github.com/Suthankan1/voltgrid/actions/runs/46957943129)

## Hosted failure evidence

The isolated Driver fixture at `ae6cc04cea34d4c0e25af1ed365e5cd22b57f13e` differs from the first PR candidate only by an intentionally failing anonymous test. Attempt 1 preserved the failing job after both uploads succeeded. The downloaded report contained 6 passes and 2 intentional failures. The screenshot artifact contained only two failed-test PNGs. The fixture branch has no delivery PR. [Driver run](https://github.com/Suthankan1/voltgrid/actions/runs/47156346310/attempts/1)

The first native Operator run exposed a race in the registration test. The previous HTTP 502 and the subsequent malformed response intentionally render the same alert. The assertion could observe the previous alert and read the mutation counter before the second request reached the fixture. The test now waits for the verification panel to identify the submitted `CP-MALFORMED` station, then checks that exactly one additional mutation occurred. The failing native check retained a counts-only artifact showing 26 passes and one failure. [Initial shard log](https://github.com/Suthankan1/voltgrid/actions/runs/47156232945/job/144431420634)
