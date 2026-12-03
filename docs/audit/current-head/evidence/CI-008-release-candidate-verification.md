# CI-008 full release candidate verification

Audited main baseline `9c12e0ac1274b1f4c8e79da9381df625168d86e9`. [CI-008 #534](https://github.com/Suthankan1/voltgrid/issues/534) reconciles the release workflow delivered by [#509](https://github.com/Suthankan1/voltgrid/pull/509), [#510](https://github.com/Suthankan1/voltgrid/pull/510), [#1120](https://github.com/Suthankan1/voltgrid/pull/1120) and later Batch 001 work.

## Release graph and acceptance scope

[Release candidate verification](../../../../.github/workflows/release-candidate.yml) runs on every PR to `main` and on manual dispatch. The `scope` job runs the regression fixture and follows [the checked-out merge tree's diff against the PR base](../../../../.github/scripts/release-pr-scope.py). Only nonempty changes made exclusively of Markdown or CSV under `docs/` select documentation scope. Mixed changes, empty diffs and manual dispatches select full scope. The release coordinator has no push trigger. Native workflows still supply main-push results.

| Job IDs | Evidence in full scope | Documentation scope |
| --- | --- | --- |
| `scope` | Determines scope using the PR merge checkout and recorded base, or selects full for manual dispatch. | Required to succeed |
| `authorization`, `station`, `operations` | Reuse three service workflows with unit/integration tests. Station and Authorization generate gRPC stubs from [the shared authorization protocol](../../../../contracts/authorization/v1). Station integration covers PostgreSQL/Flyway, Kafka/outbox and live loopback OCPP simulator cases. Operations covers PostgreSQL persistence, Kafka consumption and projections. | Skip |
| `authorization-flow` | Reuses the cross-service Authorization Flow suite. Temporary PostgreSQL, child-service startup and Station-to-Authorization calls exercise the authorization boundary. | Skip |
| `operator`, `driver` | Run build, lint, typecheck, unit and browser checks. Operator provides the build artifact used by the identity job. Driver includes its production dependency audit when called from the release workflow. | Skip |
| `identity` | Depends on `scope` and successful `operator`. Uses the Operator build from this run and runs the membership and authenticated Driver fixture with isolated Keycloak, PostgreSQL, Kafka and OCPP simulator. | Skip |
| `browser-sessions` | Builds both BFFs and runs the independent-process PostgreSQL session-store fixture with browser pages enabled. | Skip |
| `terraform`, `observability` | Reuse Terraform formatting, backend-disabled initialization, validation and offline tests, plus local endpoint, alert ownership and SLI inventory checks. | Skip |
| `image-scan` | Matrix builds three local service images, saves each ID and image, scans with digest-pinned Trivy and archives the scan report. There is no image publication step. | Skip |
| `restore`, `telemetry` | Migrate, restore and compare isolated Station and Authorization databases, verify the PostgreSQL browser-session SQL contract, and check local Prometheus discovery of Alertmanager. | Skip |
| `security`, `codeql` | Run native-equivalent security subjobs and Java/Kotlin and JS/TS CodeQL jobs through reusable workflows. | Both required to succeed |
| `result` | Always evaluates the scope result and every suite conclusion, then archives evidence. | Required to succeed |

The ten reusable calls use repository-local paths. Their normal checkout follows the caller's revision, and the release coordinator's own checkout steps use the event revision. This evidence covers the release's local and hosted fixture paths. Hardware acceptance remains separate from the simulator. Production session deployment and sizing remain [#520](https://github.com/Suthankan1/voltgrid/issues/520), owner check enforcement remains [#527](https://github.com/Suthankan1/voltgrid/issues/527), and earlier Station simulator regression acceptance remains [#538](https://github.com/Suthankan1/voltgrid/issues/538). Terraform uses offline validation and test plans, and observability exercises a runner-local alert route.

## Result contract and exact-revision evidence

The check name is `Release candidate result`. It runs with `if: always()` after the scope job and all 15 suite results. It writes `verification.json` with `GITHUB_SHA`, the hosted run URL, the selected mode, scope result and suite map. The same JSON is printed in the job summary and uploaded as `release-verification-<sha>`, with missing evidence configured as an error. The [jq verifier](../../../../.github/scripts/verify-release-result.jq) requires the exact suite key set and successful scope. Full mode requires success in every suite. Documentation mode requires successful CodeQL and security and explicit skips in the 13 other suites. Failures, cancellation, missing or extra results and unexpected skips cannot satisfy the gate.

| Evidence | Observed result |
| --- | --- |
| [Current full graph on Batch 001 candidate](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340/job/144097353518) | The artifact identifies full-mode candidate `66c2aa9315a040bc1afb63c2103519b0782cb406`. GitHub reports all 39 expanded jobs successful and the artifact reports all 15 suites successful. Candidate and merge `8de670e629fb6556a9f3e9c7b55a6d7f97ab71c3` share tree `6bdaeb6187eba96372a82b3a7aa26c824c274c60`. Current main differs from that merge only in `docs/`. |
| [Current documentation graph on CI-007 candidate](https://github.com/Suthankan1/voltgrid/actions/runs/47098360083/job/144226389882) | The artifact identifies candidate `59124491e94a8fb9272b6ae9a4a3988345dd73d7` and verifies successful CodeQL and security, successful scope and 13 intentional full-only skips. That candidate and the audited main merge share tree `866a6f8e54ab9cd30b04b127c9be31029496279d`. |
| [Original manual full run](https://github.com/Suthankan1/voltgrid/actions/runs/46955242273) | At `4c30aa9b5cb1bf89f5694bce334525b440cc88ef`, attempt one had a cancelled Firefox job, a skipped dependent membership job and a failed aggregate. Latest outcomes after the second attempt show 37 successful jobs and the original 14 successful suites. The old schema predates explicit scope fields. |
| [Station regression failure](https://github.com/Suthankan1/voltgrid/actions/runs/46957943129/job/143746451333) | At `5bd882ca406dbfe5adc935a892c3f6c8e88f14d9`, the artifact reports `station: failure` and the aggregate failed. |
| [Image and identity failures](https://github.com/Suthankan1/voltgrid/actions/runs/47035455434/job/144015760579) | At `cee48fd7383a7311250b8f58efb3325b091769fe`, image scanning and identity failed, and the aggregate propagated both failures. |

Structured YAML inspection matched the aggregator's dependency list to the workflow graph and the verifier's suite lists. Expansion of the current matrices and reusable jobs independently yielded 39 jobs and matched the hosted full candidate. The eight existing release gate fixtures, four branch-name fixtures, three local observability probes and scoped actionlint passed. Replaying the two current-schema hosted artifacts through the verifier passed both. Mutating their suite and scope conclusions in memory produced 86 rejected negative cases, including every full-suite failure, cancellation, skip and missing result. This exercised the gate without running failing production operations.

The eight proposed technical check names were confirmed on the CI-007 candidate under GitHub Actions app 15368, including the release aggregate and branch naming. The active main ruleset enforces six native CodeQL and security contexts with zero required approving reviews. [Required-check plan](../../../development/completion/REQUIRED-CHECKS.md) · [Owner governance #527](https://github.com/Suthankan1/voltgrid/issues/527)

No workflow changes were needed. The full hosted run is reused by matching source and tested tree. The current main SHA was not itself dispatched as a new full run.
