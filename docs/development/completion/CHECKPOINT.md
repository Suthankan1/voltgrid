# Execution checkpoint

## Live header (authoritative)

**Observation time (UTC):** 2026-12-04T09:45:00Z
**Observed `origin/main`:** `7f26cedb366e6e120d271f64e0e83811a495aaab` (merge of Batch 004 closeout [PR #1168](https://github.com/Suthankan1/voltgrid/pull/1168); tip of #1167 was `809f371e865f057c9350454a5cc89660eb4942aa`)
**This SHA is a snapshot of main, not the hash of the commit that contains this file.**

| Field | Current value |
| --- | --- |
| Active batch | Batch 005 (X-DOC-002…X-REPO-002 / #558–#567) |
| Latest completed task (technical) | X-REPO-001 (#566) — [PR #1178](https://github.com/Suthankan1/voltgrid/pull/1178) tip `7f080bf3f1e4af19e83d687970db070468fc249a` (49 CI green; Codex clean) |
| Active task / branch / PR | X-REPO-002 (#567) on `cursor/b005-10-generated-vendored-fd24` / [PR #1179](https://github.com/Suthankan1/voltgrid/pull/1179) |
| Verified cumulative candidate | Ancestor tip of #1170 `102dc5b8…` includes #1169 ADR reconciliation |
| Exact next dependency-ready task | **Batch 005 complete** after X-REPO-002 tip CI — stop; do not start X-REPO-003/#568 |
| Open delivery PRs (merge order) | 1) [#1169](https://github.com/Suthankan1/voltgrid/pull/1169) → 2) [#1170](https://github.com/Suthankan1/voltgrid/pull/1170) → 3) [#1171](https://github.com/Suthankan1/voltgrid/pull/1171) → 4) [#1173](https://github.com/Suthankan1/voltgrid/pull/1173) → 5) [#1174](https://github.com/Suthankan1/voltgrid/pull/1174) → 6) [#1175](https://github.com/Suthankan1/voltgrid/pull/1175) → 7) [#1176](https://github.com/Suthankan1/voltgrid/pull/1176) → 8) [#1177](https://github.com/Suthankan1/voltgrid/pull/1177) → 9) [#1178](https://github.com/Suthankan1/voltgrid/pull/1178) → 10) [#1179](https://github.com/Suthankan1/voltgrid/pull/1179) → owner merge rehearsal / handoff |
| Owner merge method | **Create a merge commit** only; do not squash/rebase the cumulative chain; do not merge later PRs first |
| Tracker (validator) | 600 tasks; statuses derived by `validate_tracker.py` (do not hand-copy counts) |
| Cloud environment | VoltGrid Development; Build identifier **not exposed** to the agent. Java 25, Node 26.14.0, pnpm 12.4.2, Docker 29.10.1, OpenSSL 3.0.13 ([B-OPENSSL-TLS](BLOCKERS.md)), Terraform CLI absent locally, actionlint present. Preserve untracked `apps/driver-web/AGENTS.md`. |
| Effective main rules (read-only) | Ruleset `28591373` (`VoltGrid main verification`) **active** on `refs/heads/main`: deletion + non_fast_forward + pull_request + required_status_checks. Zero required approving reviews observed previously; reconcile with [REQUIRED-CHECKS.md](REQUIRED-CHECKS.md) / [B-GOV](BLOCKERS.md). |
| Safe resume | `git fetch origin --prune && git rev-parse origin/main`; continue from latest green Batch 005 tip; never force-push; never push to main; never delete remote refs in this batch |

### Issue-state vs acceptance discrepancies (preserve both)

| Item | GitHub issue | Acceptance / blocker |
| --- | --- | --- |
| B-SESSION | #520 **CLOSED** | Production topology/restore still [B-SESSION](BLOCKERS.md) |
| B-GOV | #527 **CLOSED** | Independent reviews + full check set still [B-GOV](BLOCKERS.md) |
| B-FORK | #535 **CLOSED** | Hosted fork proof missing; keep **#555 OPEN** |
| X-CI-008 / X-CI-009 / X-DOC-001 | #555–#557 **OPEN** | Batch 004 tips **MERGED**; owner closure reconciliation |
| Parent roadmap | #64 **CLOSED** on GitHub | Do not reopen; do not claim programme complete; external gates remain |

### Batch 005 technical tips (unmerged on main)

| Seq | Issue | Task | PR | Verified tip | Local/hosted |
| --- | --- | --- | --- | --- | --- |
| 01 | #558 | X-DOC-002 | [#1169](https://github.com/Suthankan1/voltgrid/pull/1169) | `9863796665bbce3e4f2aeaae882fae117f342eed` | 31 CI green; Codex clean on `8fbc0295` |
| 02 | #559 | X-DOC-003 | [#1170](https://github.com/Suthankan1/voltgrid/pull/1170) | `102dc5b845eaf7e4306157088077637adfc7dfba` | 31 CI green; Codex clean on `6c7628f2` |
| 03 | #560 | X-DOC-004 | [#1171](https://github.com/Suthankan1/voltgrid/pull/1171) | (see PR tip; cumulative) | checkpoint rebuild; next → #561 |
| 04 | #561 | X-GIT-001 | [#1173](https://github.com/Suthankan1/voltgrid/pull/1173) | `a0f4d911d9dfd9bfbedc0becf79038162d81eee3` | 49 CI green; Codex clean; supersedes #1172 |
| 05 | #562 | X-GIT-002 | [#1174](https://github.com/Suthankan1/voltgrid/pull/1174) | `e5066cbfbe56c86e405ef5fb07f5096463d66636` | 49 CI green; Codex clean |
| 06 | #563 | X-GIT-003 | [#1175](https://github.com/Suthankan1/voltgrid/pull/1175) | `38ee7bb51b925606ffc398f437c39b02512e11fd` | 49 CI green; Codex clean (Maven 429 retry) |
| 07 | #564 | X-GIT-004 | [#1176](https://github.com/Suthankan1/voltgrid/pull/1176) | `fd4ff8147e7d929ca1c9616b6fe297b3ec7c28e5` | 49 CI green; Codex clean |
| 08 | #565 | X-GIT-005 | [#1177](https://github.com/Suthankan1/voltgrid/pull/1177) | `6f6279bcca6dd5e3d3d070878cb4d5d1a11da49d` | 49 CI green; Codex clean (P2 fixed) |
| 09 | #566 | X-REPO-001 | [#1178](https://github.com/Suthankan1/voltgrid/pull/1178) | `7f080bf3f1e4af19e83d687970db070468fc249a` | 49 CI green; Codex clean |
| 10 | #567 | X-REPO-002 | [#1179](https://github.com/Suthankan1/voltgrid/pull/1179) | tip CI pending | generated/vendored classification; tip CI pending |

Stop after Batch 005 (#567). Do **not** start #568 / X-REPO-003 in this assignment.

## Batch 004 delivery checkpoint (historical — MERGED)

Batch 004 (#548–#557 / X-CI-001…X-DOC-001) delivery PRs [#1158](https://github.com/Suthankan1/voltgrid/pull/1158)–[#1167](https://github.com/Suthankan1/voltgrid/pull/1167) and closeout [#1168](https://github.com/Suthankan1/voltgrid/pull/1168) are **MERGED**. Final closeout merge SHA is observed main `7f26cedb…`. Issue tips vs merge SHAs are recorded in Batch 004 closeout evidence; #555–#557 may remain OPEN on GitHub despite MERGED ledger rows.

Historical pre-merge notes below are retained for audit; they are **not** live open-PR guidance.

Batch 004 started from `origin/main` `bd1e0c668953637b5517f655aa2cf12d7ac0994e`. Ordinary merge commits were used. Environment notes from that batch (OpenSSL 3.0.13, Terraform CLI absent locally) remain valid leads under [B-OPENSSL-TLS](BLOCKERS.md).

| Issue | PR | Merge SHA (recorded) | Final PR head |
| --- | --- | --- | --- |
| #548 | #1158 | `9c9c952f98b06d6bdd51b17c4bd7cbe6b864b685` | `71f037ec0d61eabd5eab3e2350b867851e7f7672` |
| #549 | #1159 | `66e96d0f8886457df2b31f9f2ff4c2122dc2660d` | `d71c0af4694e4424c2737be3416a499755e01069` |
| #550 | #1160 | `feb24c7660899a71535e5003862d4ebc50c34e16` | `7ab08ee8eed4d3f5aa45c273537cd8c963344b21` |
| #551 | #1161 | `02165c3941b0a03ee4c47a7f2cf1a206c5f4bfa4` | `907e9688dd734c2027767741f86fca800010caeb` |
| #552 | #1162 | `7012c44364823ee781668e432f2109e062bfab6c` | `62dd739922c7573ddd9593e72df1eb50d81271af` |
| #553 | #1163 | `b994c2b56779495781c34a6546d1f611f600b203` | `87b9e945ca26503ac9eea9db30620f50c3681f0b` |
| #554 | #1164 | `78a48b1882189a2b79e222a4c25cb8c7338e26ba` | `8a9fa5079e09975a8daa50d6ff0b9528bb3ba792` |
| #555 | #1165 | `f4ebf8fc9f4521f9a7dd6f22693ccc96a6a27a64` | `4f8bfbe12c8d19eaf63db9a4ba917656e2681b5f` |
| #556 | #1166 | `5e9a50e613fdd69bbf7fe53c331cc444077bea46` | `73ccbfb3e6c0ee2ccb16c348f9961584ceaaea5f` |
| #557 | #1167 | `809f371e865f057c9350454a5cc89660eb4942aa` | `98134d6c713a0951ea5e9af38dcd3916e52ff6eb` |
| closeout | #1168 | `7f26cedb366e6e120d271f64e0e83811a495aaab` | `6fb7df3d7d696077c00df7d511b07e25fe47500c` |

Do not treat the historical “Task 01 is on PR #1158” narrative as current work. GitHub #520/#527/#535 are CLOSED while [B-SESSION](BLOCKERS.md), [B-GOV](BLOCKERS.md), and [B-FORK](BLOCKERS.md)/#555 still record missing external evidence.

## Batch 003 delivery checkpoint (historical)

Batch 003 issues #538–#547 are CLOSED. Delivery PRs #1147–#1157 are MERGED onto `main` as ordinary merge commits. Final tip `bd1e0c668953637b5517f655aa2cf12d7ac0994e`.

| Issue | PR | Merge SHA | Final PR head (pre-merge tip) |
| --- | --- | --- | --- |
| #538 | #1147 | `7a46d47e0c9b0a30eb2e38f8942a720be1770f9d` | `0e78ad6a44a7bc37abf8897b4a30a4755fb8d501` |
| #539 | #1148 | `85086bb4e6569edf030b74913c67cddafdae9439` | `b888fb103c2c95e37617fb7e835c73ae2c3e6f89` |
| #540 | #1149 | `39394503cab7c1af5258344862e0a7f76cec3f2f` | `61c51caafd1d136a14ba24887d3b0fb4318c7315` |
| #541 | #1151 | `7cd6d012454103f7f771a26d2de8892546cb884b` | `97e577941e108f3344090b999046fdc8f2705701` |
| #542 | #1152 | `bbd7cee5d9af46bc3e5ea35e7a25cccaab6505fd` | `d94570789c6b0b8c00cd5d4765210b2308277f5e` |
| #543 | #1153 | `6d673f578f6f077e11b2169028e7db7d41c6c58c` | `02faf72979f5255cbb2d283c920ebdfd1f482962` |
| #544 | #1154 | `e5f70e2e852708ba881f43c6bfadf01a47a4b12e` | `301550ae7625db5af0723ecdbaa68b10b2b72109` |
| #545 | #1155 | `74caddf3200eaa3bcd7fb57d9e2f02025231d4cb` | `06d1ba3fc0fd8367aeda7190a3844725240e31b3` |
| #546 | #1156 | `ba9e2c7ae5b6cecc10026f64343d5946d38ff399` | `37ea228c1942938f0188e3ef6f41b68af53a9a20` |
| #547 | #1157 | `bd1e0c668953637b5517f655aa2cf12d7ac0994e` | `8a926548101b8ddf36ab6b2652cf83e9ecfc8d08` |

Independent human review limitations from Batch 003 remain historical. The optional delete of remote branch `{branch}` at closed #474 head `17b892f96e394a5e9e4aff392fda5b6bf5e6033d` was not performed by the agent.

## Batch 002 delivery checkpoint

Active work is the Batch 002 closeout on `docs/batch-002-closure-report`. The [closeout report](EVIDENCE.md#batch-002-closeout) records all ten task outcomes. Use `gh pr view docs/batch-002-closure-report --repo Suthankan1/voltgrid --json number,state,headRefOid,reviewDecision,statusCheckRollup,url` to locate the closeout PR and its verified revision. The scoped branch records the tracker update in its delivery commit.

CI-012 ([#537](https://github.com/Suthankan1/voltgrid/issues/537)) merged through [PR #1142](https://github.com/Suthankan1/voltgrid/pull/1142) as `7a23810120ff680016df159f97a65396c5fd6382`. Candidate `0171772fb4e13c3e8718c8947f6dd452c634755a` has the same tree. All 71 PR checks, 39 full-release jobs and nine native main workflows passed. Both intentional Driver failure attempts retained their screenshots and counts with a failed job conclusion. [Full release](https://github.com/Suthankan1/voltgrid/actions/runs/47157343358)

The independent reviews for issues #528–#537 remain outstanding. The repository owner must provide authorized hosted fork evidence for #535 and reconcile the approval and check requirements in #527. Production BFF session acceptance #520 remains under B-SESSION. The original workspace's untracked `docs/programme/completion-2026-12-02/` directory is preserved. The batch stops at this closeout and requires a separate assignment for the next programme work.

Verified the final Batch 001 implementation merge at `8de670e629fb6556a9f3e9c7b55a6d7f97ab71c3` after [PR #1130](https://github.com/Suthankan1/voltgrid/pull/1130) merged on 2026-12-03. GitHub closed #526. The [Batch 001 closeout](EVIDENCE.md#batch-001-closeout) records all ten priority items.

[GitHub issue mapping](GITHUB-ISSUES.csv) records all 600 canonical tasks. Read [the mapping conventions](README.md#github-issue-mapping) and [verification evidence](EVIDENCE.md#batch-001-github-issue-verification) before changing issue links or queue positions.

CI-005-MEMBERSHIP (#517) closed after verifying the work merged in #516. [Closure evidence](https://github.com/Suthankan1/voltgrid/issues/517#issuecomment-7367208100)

CI-005 ([#518](https://github.com/Suthankan1/voltgrid/issues/518)) passed all 59 final PR checks and all 37 release jobs. The checked candidate and owner-merged main have the same tree. See the [Maven build inventory](EVIDENCE.md#ci-005-maven-bootstrap-and-dependency-resolution).

CI-009 ([#519](https://github.com/Suthankan1/voltgrid/issues/519)) passed all 48 PR checks, including 38 release jobs. [The required-check plan](REQUIRED-CHECKS.md) records owner enforcement under #527. [Closure evidence for #519](https://github.com/Suthankan1/voltgrid/issues/519#issuecomment-7369278940)

AUD-NEW-012-RUNTIME ([#989](https://github.com/Suthankan1/voltgrid/issues/989)) passed all 59 PR checks, including 39 release jobs. Independent-process PostgreSQL and Keycloak tests passed all six cases. The tested PR and merged main trees match. Production rollout and owner verification remain tracked under [#520](https://github.com/Suthankan1/voltgrid/issues/520). [Closure evidence for #989](https://github.com/Suthankan1/voltgrid/issues/989#issuecomment-7369277639)

AUD-NEW-011 merged through #1122. The PR head, hosted candidate and main have the same tree. All 62 reported checks and all five native main workflows passed. [Closure evidence for #521](https://github.com/Suthankan1/voltgrid/issues/521#issuecomment-7369327144)

X-FE-002 merged through #1123. All 57 reported checks passed after one failed-job retry. GitHub closed #522 through its closing reference. [Hosted release](https://github.com/Suthankan1/voltgrid/actions/runs/47045510666/attempts/2) · [Route matrix](../../audit/current-head/evidence/X-FE-002-driver-route-ownership.md)

X-FE-003 merged through #1124. The PR, release candidate and main have the same tree. All 59 reported PR checks passed after one native Chromium installation retry. All 39 release jobs and five main workflows passed. [Closure evidence for #523](https://github.com/Suthankan1/voltgrid/issues/523#issuecomment-7370022413)

X-FE-004 merged through #1125. The same-tree hosted candidate passed eight production-browser and shared-session cases. All 58 reported PR checks and 39 release jobs passed. [Closure evidence for #524](https://github.com/Suthankan1/voltgrid/issues/524#issuecomment-7370285756)

C-DRV01-01 merged through #1126. All 18 applicable checks passed, with 13 intentional docs-mode skips. The [Driver PWA trace](../../audit/current-head/evidence/C-DRV01-01-driver-pwa-acceptance-trace.md) maps the original #30 criteria to current source, runtime evidence and follow-up issues. [Closure evidence for #525](https://github.com/Suthankan1/voltgrid/issues/525#issuecomment-7370372759)

C-DRV01-06 ([#526](https://github.com/Suthankan1/voltgrid/issues/526)) delivered a partial slice in #1127. The merged tree matches the tested candidate. All 66 reported checks and all 39 release jobs passed, including the [authenticated Driver and membership fixture](https://github.com/Suthankan1/voltgrid/actions/runs/47055642430/job/144080681627). #526 and parent #30 remain open.

The continuous simulator ownership prerequisite merged through #1128 with the tested tree, 65 passing PR checks and 39 passing release jobs. [Hosted Driver and membership fixture](https://github.com/Suthankan1/voltgrid/actions/runs/47057565676/job/144086618640)

The C-DRV01-06 complaint slice merged in #1130. [Complaint verification](../../audit/current-head/evidence/C-DRV01-06-driver-complaints.md) records the authenticated Driver scope and links the wider Driver and support work. Nine batch issues are closed. #520 remains open under B-SESSION.

AUD-NEW-012-DB ([#988](https://github.com/Suthankan1/voltgrid/issues/988)) merged through #595. The database contract passed five PostgreSQL cases in the checked merge candidate, whose tree matches main. The five database contract cases also passed on the resumed baseline. Production rollout remains under #520. [Closure evidence for #988](https://github.com/Suthankan1/voltgrid/issues/988#issuecomment-7369280088)

Ruleset 28591373 now requires PRs with resolved conversations and six strict status checks. The owner still needs to enforce independent approvals and the full check set under #527. See [B-GOV](BLOCKERS.md). At each merge, verify main and record the actual merge and check evidence.
