# CI-006 main-branch cancellation verification

Baseline `b88914004f89caab1a533ad5418c5ea7df9161a7`. This is current evidence for [CI-006 #532](https://github.com/Suthankan1/voltgrid/issues/532). The [historical record](AUD-NEW-005-main-ci-concurrency.md) describes #477's initial fix.

## Policy and workflow coverage

The recovery audit reconstructed 48 cancelled main push runs across 16 revisions. Operator Web, CodeQL and Security Scanning keyed runs by branch ref and cancelled in-progress work. #477 keyed those groups by PR number or commit SHA. #509 added the current run-ID fallback and PR-only cancellation condition. [Historical failure register](../CI-002-failure-register.md#main-push-cancellations) · [PR #477](https://github.com/Suthankan1/voltgrid/pull/477) · [PR #509](https://github.com/Suthankan1/voltgrid/pull/509)

The ten grouped workflows use `<prefix>-${{ github.workflow }}-${{ github.event.pull_request.number || github.run_id }}` and enable in-progress cancellation only when `github.event_name == 'pull_request'`. No job defines its own group.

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
| [Release candidate verification](../../../../.github/workflows/release-candidate.yml) | — | Manual dispatch without a coordinator group |
| [Security Scanning](../../../../.github/workflows/security-scan.yml) | `security-scan` | Main push, manual dispatch and Monday 04:00 UTC schedule |
| [Station Service CI](../../../../.github/workflows/station-service-ci.yml) | `station-service-ci` | Main push and manual dispatch |
| [Terraform configuration](../../../../.github/workflows/terraform-ci.yml) | `terraform-ci` | Main push and manual dispatch |

- Distinct PR numbers isolate independent PRs. Another event for the same PR can supersede its earlier run within that workflow. The workflow prefix and caller workflow name isolate standalone checks from reusable release checks launched for the same PR.
- Push, scheduled and manual runs use distinct run IDs. Successive pushes and separate dispatches at the same SHA stay in separate groups. Standalone path filters still determine whether a workflow runs.
- #1120 made the release result report on every PR to main. The coordinator has no workflow group and calls the ten reusable workflows according to scope. A superseded PR can cancel older reusable checks for the same PR. The aggregate requires success for every applicable suite and fails on cancellation. It allows skips for the expected documentation subset. Manual release dispatch selects full verification at the requested revision. [CI-009 change #1120](https://github.com/Suthankan1/voltgrid/pull/1120) · [Release result verifier](../../../../.github/scripts/verify-release-result.jq)

## Hosted evidence

Two bounded, paginated queries collected 234 main-push records created between 2026-12-02 13:49:45 UTC and 2026-12-03 09:34:25 UTC. The snapshot contained 230 successful results, three failures, zero cancellations and one pending run. The pending CodeQL run later passed. These outcomes describe the sampled window and can include retries. The overlaps below use first-attempt job intervals.

| Adjacent first-parent main revisions | Workflow | Earlier job interval (UTC, Dec 2) | Later job interval (UTC, Dec 2) | Outcome |
| --- | --- | --- | --- | --- |
| `7bddc6639e94c69e20550eb8c2646902a03dbe76` → `22d5a8964b94f3a37064f5054041d70371cf6734` | CodeQL | [17:58:40–18:03:07](https://github.com/Suthankan1/voltgrid/actions/runs/46935210958) | [17:59:06–18:04:05](https://github.com/Suthankan1/voltgrid/actions/runs/46935233881) | Both passed |
| Same revisions | Security Scanning | [17:58:41–17:59:32](https://github.com/Suthankan1/voltgrid/actions/runs/46935210924) | [17:59:07–17:59:55](https://github.com/Suthankan1/voltgrid/actions/runs/46935233842) | Both passed |
| Same revisions | Driver Web | [17:58:41–17:59:21](https://github.com/Suthankan1/voltgrid/actions/runs/46935210959) | [17:59:06–17:59:49](https://github.com/Suthankan1/voltgrid/actions/runs/46935233870) | Both passed |
| `94e7704b8c7ba5b713aeeb7c280849b14818c60f` → `962f9d3299b4e1f6bcbfe50fbabc883a1c93d4bc` | Operator Web | [19:10:14–19:17:32](https://github.com/Suthankan1/voltgrid/actions/runs/46948258444) | [19:17:28–19:26:23](https://github.com/Suthankan1/voltgrid/actions/runs/46949519831) | Both passed |

The first three pairs used the historical SHA-based policy. The Operator pair used the current run-ID expression. Git first-parent checks confirm both adjacent revision pairs. Job metadata shows that the newer runs started while jobs for the previous revision were active.

At adjacent current revisions `878303321aac6234aed98ec5601670f69f441c60` and `b88914004f89caab1a533ad5418c5ea7df9161a7`, [earlier CodeQL](https://github.com/Suthankan1/voltgrid/actions/runs/47075745924), [later CodeQL](https://github.com/Suthankan1/voltgrid/actions/runs/47077346971), [earlier Security Scanning](https://github.com/Suthankan1/voltgrid/actions/runs/47075746038) and [later Security Scanning](https://github.com/Suthankan1/voltgrid/actions/runs/47077346821) all passed. These runs were sequential. The [manual Operator run](https://github.com/Suthankan1/voltgrid/actions/runs/47076531187) completed on the earlier revision. The [CI-004 candidate](https://github.com/Suthankan1/voltgrid/actions/runs/47076840507) demonstrates that the release and native CodeQL and Security checks can complete independently on the same PR. [Previous adjacent CodeQL evidence](https://github.com/Suthankan1/voltgrid/actions/runs/46961183217)

## Limits and disposition

Hosted overlap was examined in four workflow families. The remaining workflows, scheduled scans and same-PR supersession were checked in source. No commits were created to manufacture overlap. Manual cancellation and runner limits can still interrupt a job. Cancellation remains an incomplete result.

Structured YAML checks verified 12 workflows, 10 unique group prefixes, 10 reusable release calls and zero job-level concurrency blocks. The release-gate suite passed all eight fixtures, including cancellation. This task needed evidence reconciliation only. [Required-check plan](../../../development/completion/REQUIRED-CHECKS.md) · [Owner governance #527](https://github.com/Suthankan1/voltgrid/issues/527) · [Related issue #543](https://github.com/Suthankan1/voltgrid/issues/543)
