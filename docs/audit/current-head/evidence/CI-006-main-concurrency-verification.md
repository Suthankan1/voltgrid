# CI-006 / X-CI-002 main-branch cancellation verification

Current baseline `71f037ec0d61eabd5eab3e2350b867851e7f7672` (Batch 004 / 01 head; workflows identical to `main` `bd1e0c668953637b5517f655aa2cf12d7ac0994e`). This refresh is evidence for [X-CI-002 #549](https://github.com/Suthankan1/voltgrid/issues/549). It credits [CI-006 #532](https://github.com/Suthankan1/voltgrid/issues/532) / [PR #1136](https://github.com/Suthankan1/voltgrid/pull/1136), [AUD-NEW-005 #543](https://github.com/Suthankan1/voltgrid/issues/543) / [PR #1153](https://github.com/Suthankan1/voltgrid/pull/1153), and the original [PR #477](https://github.com/Suthankan1/voltgrid/pull/477) fix. The [historical record](AUD-NEW-005-main-ci-concurrency.md) describes #477's initial change. Earlier CI-006 baseline `b88914004f89caab1a533ad5418c5ea7df9161a7` remains historical.

## Policy and workflow coverage

The recovery audit reconstructed 48 cancelled main push runs across 16 revisions. Operator Web, CodeQL and Security Scanning keyed runs by branch ref and cancelled in-progress work. #477 keyed those groups by PR number or commit SHA. #509 added the current run-ID fallback and PR-only cancellation condition. [Historical failure register](../CI-002-failure-register.md#main-push-cancellations) · [PR #477](https://github.com/Suthankan1/voltgrid/pull/477) · [PR #509](https://github.com/Suthankan1/voltgrid/pull/509)

On the current baseline, structured inspection of all 12 tracked workflows finds:

- Ten workflows define concurrency groups of the form `<prefix>-${{ github.workflow }}-${{ github.event.pull_request.number || github.run_id }}` and set `cancel-in-progress` only when `github.event_name == 'pull_request'`.
- `branch-name.yml` and `release-candidate.yml` define no workflow concurrency group.
- Zero job-level concurrency blocks.
- The release coordinator calls the ten reusable workflows according to scope. A superseded PR can cancel older reusable checks for the same PR. The aggregate requires success for every applicable suite and fails on cancellation; documentation mode allows the expected skips.

| Workflow | Prefix | Direct non-PR events |
| --- | --- | --- |
| [Authorization Flow E2E](../../../../.github/workflows/authorization-flow-e2e.yml) | `authorization-flow-e2e` | Main push and manual dispatch |
| [Authorization Service CI](../../../../.github/workflows/authorization-service-ci.yml) | `authorization-service-ci` | Main push and manual dispatch |
| [Branch naming](../../../../.github/workflows/branch-name.yml) | — | Push and manual dispatch without a group |
| [CodeQL Analysis](../../../../.github/workflows/codeql.yml) | `codeql` | Main push, manual dispatch and Monday 06:00 UTC schedule |
| [Driver Web CI](../../../../.github/workflows/driver-web-ci.yml) | `driver-web` | Main push and manual dispatch |
| [Local Observability CI](../../../../.github/workflows/local-observability-ci.yml) | `local-observability-ci` | Main push and manual dispatch |
| [Operations Service CI](../../../../.github/workflows/operations-service.yml) | `operations-service` | Main push and manual dispatch |
| [Operator Web CI](../../../../.github/workflows/operator-web-ci.yml) | `operator-web` | Main push and manual dispatch |
| [Release candidate verification](../../../../.github/workflows/release-candidate.yml) | — | Manual/PR dispatch without a coordinator group |
| [Security Scanning](../../../../.github/workflows/security-scan.yml) | `security-scan` | Main push, manual dispatch and Monday 04:00 UTC schedule |
| [Station Service CI](../../../../.github/workflows/station-service-ci.yml) | `station-service-ci` | Main push and manual dispatch |
| [Terraform configuration](../../../../.github/workflows/terraform-ci.yml) | `terraform-ci` | Main push and manual dispatch |

## Hosted evidence (Batch 004 refresh)

A paginated sample of the latest 80 main-branch workflow runs (queried 2026-12-04) contained 79 successes and 1 cancellation. The cancellation is [Operator Web CI 47164072406](https://github.com/Suthankan1/voltgrid/actions/runs/47164072406) on `4553f3ac3ed416023ef4d6a9629d17c39d312ff9`, previously recorded in Batch 003 as a Chromium shard timeout at the 10-minute job limit rather than cross-SHA supersession. CodeQL and Security Scanning for that same push succeeded.

During the rapid Batch 003 merge sequence on 2026-12-04, consecutive main CodeQL and Security Scanning push runs completed successfully for adjacent merge commits, including:

| Adjacent main revisions | Workflow | Earlier run | Later run | Outcome |
| --- | --- | --- | --- | --- |
| `ba9e2c7ae5b6…` → `bd1e0c668953…` | CodeQL | [47259015138](https://github.com/Suthankan1/voltgrid/actions/runs/47259015138) created 03:25:04Z, Java job 03:25:07–03:27:13Z | [47259092544](https://github.com/Suthankan1/voltgrid/actions/runs/47259092544) created 03:25:40Z, Java job 03:25:43–03:28:20Z | Both passed while overlapping |
| Same revisions | Security Scanning | [47259015004](https://github.com/Suthankan1/voltgrid/actions/runs/47259015004) | [47259092514](https://github.com/Suthankan1/voltgrid/actions/runs/47259092514) | Both passed |

The later CodeQL run started while the earlier revision's Java analysis was still running. Both immutable SHAs completed successfully, so a newer main push did not cancel the older revision.

Intentional same-PR supersession remains correctly reported as incomplete: on #1152, superseded release run [47189472552](https://github.com/Suthankan1/voltgrid/actions/runs/47189472552) cancelled CodeQL jobs and failed the release result; replacement [47189662070](https://github.com/Suthankan1/voltgrid/actions/runs/47189662070) passed.

## Local verification

- Structured concurrency audit of 12 workflow files: 10 PR-only cancellation groups, 0 job-level groups, group expressions include `github.workflow` and `pull_request.number || run_id`.
- `python3 tests/infrastructure/test-release-gate.py -v`: 8 passed, 0 failed (includes cancellation handling).
- No workflow YAML changed for this reconciliation.

## Limits and disposition

Hosted overlap was re-checked on CodeQL/Security during consecutive main merges. Remaining workflows rely on the same group expressions verified in source. Manual cancellation and runner/job timeouts can still interrupt a job; those are incomplete results, not concurrency supersession. Owner enforcement of required checks remains separate under [B-GOV](../../../development/completion/BLOCKERS.md) even though GitHub #527 is closed. This task needed evidence reconciliation only.
