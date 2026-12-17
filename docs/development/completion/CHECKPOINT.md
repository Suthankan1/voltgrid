# Execution checkpoint

## Live header (authoritative)

**Observation time (UTC):** 2026-12-17T13:05:00Z
**Observed `origin/main`:** `aebc02ef312639f7e359b886bf21c8fde6005608` (#1213 ENG-203-09 merged; Batch 008 software 9/11 on main)
**This SHA is a snapshot of main, not the hash of the commit that contains this file.**

| Field | Current value |
| --- | --- |
| Active batch | Batch 008 remaining: ENG-203-11 (#603) agent-active, then VG-204 / VG-205 |
| Latest completed task (technical) | ENG-203-10 (#602) frozen merge-ready [#1214](https://github.com/Suthankan1/voltgrid/pull/1214) tip `ed5ff9dd…`; ENG-203-09 MERGED |
| Active task / branch / PR | ENG-203-11 (#603) [#1216](https://github.com/Suthankan1/voltgrid/pull/1216) on `cursor/b008-eng-203-11-local-profile-clean-fd24` (supersedes #1215) |
| Verified cumulative candidate | ENG-203-10 tip `ed5ff9dd…` (descendant of main `aebc02ef…` via ordinary merge ancestry); next branch from this tip |
| Exact next dependency-ready task | Complete ENG-203-11 freeze then VG-204 ENG-204-01 (#604). Do **not** claim live VPC/ACM/MSK/RDS plan or VG-202 external gates closed. |
| Open delivery PRs (merge order) | Frozen [#1214](https://github.com/Suthankan1/voltgrid/pull/1214) → [#1216](https://github.com/Suthankan1/voltgrid/pull/1216) (supersedes #1215); Dependabot [#1211](https://github.com/Suthankan1/voltgrid/pull/1211) untouched |
| Owner merge method | Ordinary merge commits; never squash cumulative layers; agent does not merge. |
| Tracker (validator) | 600 tasks; statuses derived by `validate_tracker.py` (do not hand-copy counts) |
| Cloud environment | VoltGrid Development; Build identifier **not exposed**. Usage **not exposed**. Java 25, Node v22 / pnpm 10, Docker up, OpenSSL 3.0.13, Terraform **1.16.3** installed ephemerally for ENG-203-10 offline gates. |
| Effective main rules (read-only) | Ruleset `28591373` (`VoltGrid main verification`) **active** on `refs/heads/main`. Reconcile with [REQUIRED-CHECKS.md](REQUIRED-CHECKS.md) / [B-GOV](BLOCKERS.md). |
| Safe resume | `git fetch origin --prune && git rev-parse origin/main`; continue ENG-203-11 from tip `077b3734…`; never force-push main; never delete remote refs |

### Issue-state vs acceptance discrepancies (preserve both)

| Item | GitHub issue | Acceptance / blocker |
| --- | --- | --- |
| B-SESSION | #520 **CLOSED** | Production topology/restore still [B-SESSION](BLOCKERS.md) |
| B-GOV | #527 **CLOSED** | Independent reviews + full check set still [B-GOV](BLOCKERS.md) |
| B-FORK | #535 **CLOSED** | Hosted fork proof missing; keep **#555 OPEN** |
| X-CI-008 / X-CI-009 / X-DOC-001 | #555–#557 **OPEN** | Batch 004 tips **MERGED**; owner closure reconciliation |
| Parent roadmap | #64 **CLOSED** on GitHub | Do not reopen; do not claim programme complete; external gates remain |

### Batch 005 technical tips (live merge status)

| Seq | Issue | Task | PR | Verified tip | Local/hosted |
| --- | --- | --- | --- | --- | --- |
| 01 | #558 | X-DOC-002 | [#1169](https://github.com/Suthankan1/voltgrid/pull/1169) | merge `35957f894ad3059f6726a3dae5818e66dc4c511b` | **MERGED** ordinary merge |
| 02 | #559 | X-DOC-003 | [#1170](https://github.com/Suthankan1/voltgrid/pull/1170) | merge `bcb666918d05ab47b4d03270ed8fee4a8edabfc7` | **MERGED** ordinary merge |
| 03 | #560 | X-DOC-004 | [#1171](https://github.com/Suthankan1/voltgrid/pull/1171) | merge `25c437e10d62b8e05727622d5e68640f3e8e21c9` | **MERGED** ordinary merge; main tip |
| 04 | #561 | X-GIT-001 | [#1173](https://github.com/Suthankan1/voltgrid/pull/1173) | merge `7feee6fbe382ef3a1edaea532141dbd30075b85b` | **MERGED** (also via prior #1172 `3b64a445`) |
| 05 | #562 | X-GIT-002 | [#1174](https://github.com/Suthankan1/voltgrid/pull/1174) | merge `89a1667556ff4c9b61ba28bcbdaf8e002942afa4` | **MERGED** ordinary merge |
| 06 | #563 | X-GIT-003 | [#1175](https://github.com/Suthankan1/voltgrid/pull/1175) | merge `e8cd1985db9a21917703d5045fd03acd337f97cc` | **MERGED** ordinary merge |
| 07 | #564 | X-GIT-004 | [#1176](https://github.com/Suthankan1/voltgrid/pull/1176) | merge `101fd16e23bc977b966509385074877833af5f5d` | **MERGED** ordinary merge |
| 08 | #565 | X-GIT-005 | [#1177](https://github.com/Suthankan1/voltgrid/pull/1177) | merge `d3716e3578111edbff33bb6d8285aacb46c02d60` | **MERGED** ordinary merge |
| 09 | #566 | X-REPO-001 | [#1178](https://github.com/Suthankan1/voltgrid/pull/1178) | merge `66f15b5976feedad65cdc80809922a3e44dc8cab` | **MERGED** ordinary merge |
| 10 | #567 | X-REPO-002 | [#1179](https://github.com/Suthankan1/voltgrid/pull/1179) | merge `2a2bc51caf25c9258318625d5a7b325f4e33f951` | **MERGED** ordinary merge |

Batch 005 complete (historical tips above).

### Batch 006 technical tips (MERGED)

| Group | Issues | Tasks | PR | Merge SHA |
| --- | --- | --- | --- | --- |
| A | #568–#569 | X-REPO-003 / X-REPO-004 | [#1181](https://github.com/Suthankan1/voltgrid/pull/1181) | `f826685e87e6db3db4a671c9e492019665f27b2f` |
| B | #570–#572 | ENG-201-01…03 | [#1184](https://github.com/Suthankan1/voltgrid/pull/1184) | `eef16ef74ce6ae3ce4113860c4e40a3ade143962` |
| C | #573–#575 | ENG-201-04…06 | [#1185](https://github.com/Suthankan1/voltgrid/pull/1185) | `6db6b198c6cfba266300881cbfe57f6c6c47b646` |
| D | #576–#577 | ENG-201-07…08 | [#1186](https://github.com/Suthankan1/voltgrid/pull/1186) | `f805322a84321234ead45a2cd8569362029c08f6` |

### Batch 007 technical tips

| Seq | Issue | Task | PR | Verified tip / merge | Status |
| --- | --- | --- | --- | --- | --- |
| 01 | #578 | ENG-202-01 | [#1187](https://github.com/Suthankan1/voltgrid/pull/1187) | merge `035c97f9782a2d6c2587c909418eef60d83f76a5` | **MERGED** |
| 02 | #579 | ENG-202-02 | [#1188](https://github.com/Suthankan1/voltgrid/pull/1188) | merge `a67f85e07f93bbddbd983bde5ba4bab8b35eb96c` | **MERGED** |
| 03 | #580 | ENG-202-03 | [#1189](https://github.com/Suthankan1/voltgrid/pull/1189) | merge `2746d258f23d2ea2647969f906d33c7e9ce893d6` | **MERGED** |
| 04 | #581 | ENG-202-04 | [#1190](https://github.com/Suthankan1/voltgrid/pull/1190) | merge `7ee7d2979480b1fff1fce255a49b5a9328aabf7f` | **MERGED** |
| 05 | #582 | ENG-202-05 | [#1191](https://github.com/Suthankan1/voltgrid/pull/1191) | merge `d735ffdaa0e5892a85a9c727fc23af34b009e0b1` | **MERGED** |
| 06 | #583 | ENG-202-06 | [#1192](https://github.com/Suthankan1/voltgrid/pull/1192) | merge `f2d4f0e8377ae3338070b0e50a80dbb956e5a4f6` | **MERGED** |
| 07 | #584 | ENG-202-07 | [#1193](https://github.com/Suthankan1/voltgrid/pull/1193) | merge `4815787e7228ae73b0058a84c9a3829a35aa2ad6` | **MERGED** |
| 08 | #585 | ENG-202-08 | [#1194](https://github.com/Suthankan1/voltgrid/pull/1194) | merge `7809cff0fe9413446d93f0ca8fcad63af152d75c` | **MERGED** |
| 09 | #586 | ENG-202-09 | [#1195](https://github.com/Suthankan1/voltgrid/pull/1195) | merge `8ab48ca481dabfffc60021c113f3d50b27a6976f` (tested `419e0855…`) | **MERGED** |
| 10 | #587 | ENG-202-10 | [#1196](https://github.com/Suthankan1/voltgrid/pull/1196) | merge `b4cb831f01f41fdb17ed71795b32cf29f5c2e614` (tested `5c783548…`) | **MERGED** |
| 11 | #588 | ENG-202-11 | [#1197](https://github.com/Suthankan1/voltgrid/pull/1197) | merge `02f4ede8c4fac940ad9bf61bb076d482203f49a5` (tested `0147e7ab…`) | **MERGED** |
| 12 | #589 | ENG-202-12 | [#1198](https://github.com/Suthankan1/voltgrid/pull/1198) | merge `0f0821d0d836367bb43b7d33b7d1bd730522076f` (tested `ba53aedf…`) | **MERGED** |
| 13 | #590 | ENG-202-13 | [#1199](https://github.com/Suthankan1/voltgrid/pull/1199) | merge `1b48ab01478a2f1af0037baa2778e60ed18aa721` (tested `005fa0a4…`) | **MERGED** |
| 14 | #591 | ENG-202-14 | [#1200](https://github.com/Suthankan1/voltgrid/pull/1200) | merge `2800ebcfeefd0b727b33f339d1cb6d8651b2f755` (tested `2f4410d8…`) | **MERGED** |

Ledger `verified_sha` holds the evidenced tested tip (not the GitHub merge commit); merge SHAs are in `implementation_sha` for MERGED rows. Batch 006 and Batch 007 software are on main. MFA/recovery/human a11y/production IdP remain [external](../../programme/recovery-2026-12-02/13-human-and-external-gates.md).

### Batch 008 technical tips (ENG-203 software on main; ledger reconcile)

| Seq | Issue | Task | PR | Tested tip | Merge SHA | Status |
| --- | --- | --- | --- | --- | --- | --- |
| 01 | #592 | ENG-203-01 | [#1203](https://github.com/Suthankan1/voltgrid/pull/1203) | `16c0d068…` | `cf598007…` | **MERGED** (GitHub issue may remain OPEN) |
| 02 | #593 | ENG-203-02 | [#1204](https://github.com/Suthankan1/voltgrid/pull/1204) | `caadba6f…` | `c73b55d6…` | **MERGED** |
| 03 | #594 | ENG-203-03 | [#1205](https://github.com/Suthankan1/voltgrid/pull/1205) | `2bddb3c1…` | `88a857e7…` | **MERGED** |
| 04 | #596 | ENG-203-04 | [#1206](https://github.com/Suthankan1/voltgrid/pull/1206) | `15e5c464…` | `1b92df7a…` | **MERGED** |
| 05 | #597 | ENG-203-05 | [#1207](https://github.com/Suthankan1/voltgrid/pull/1207) | `8ba3e286…` | `ddb4ecfe…` | **MERGED** |
| 06 | #598 | ENG-203-06 | [#1208](https://github.com/Suthankan1/voltgrid/pull/1208) | `047135da…` | `75556d06…` | **MERGED** |
| 07 | #599 | ENG-203-07 | [#1209](https://github.com/Suthankan1/voltgrid/pull/1209) | `1d170de6…` | `80a7f0ca…` | **MERGED** (issue CLOSED) |
| 08 | #600 | ENG-203-08 | [#1210](https://github.com/Suthankan1/voltgrid/pull/1210) | `9f61b3bb…` | `4b55b008…` | **MERGED** (issue CLOSED); static SG/Compose only — live VPC OPEN |
| 09 | #601 | ENG-203-09 | [#1213](https://github.com/Suthankan1/voltgrid/pull/1213) | tested `98c735fc…` | `aebc02ef…` | **MERGED** ordinary merge |
| 10 | #602 | ENG-203-10 | [#1214](https://github.com/Suthankan1/voltgrid/pull/1214) | tip `ed5ff9dd…` (tested `9eb173ba…`) | — | **VERIFIED** freeze; RC SUCCESS; Codex clean; AWS plan BLOCKED_ENVIRONMENT |
| 11 | #603 | ENG-203-11 | [#1216](https://github.com/Suthankan1/voltgrid/pull/1216) | tip `fbc082bb…` | — | **PR_OPEN** (agent-active; supersedes #1215 GG history) |

Limitations preserved: live ACM/MSK/RDS/WSS cutover, production trusted-proxy CIDRs, Station `assign_public_ip=true` residual, Dependabot #1211 untouched.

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
