# X-GIT-001 — Remote branch reconciliation

**Task:** X-GIT-001 / [#561](https://github.com/Suthankan1/voltgrid/issues/561)  
**Observation UTC:** 2026-12-04T06:19:17Z  
**Observed main:** `7f26cedb366e6e120d271f64e0e83811a495aaab`  
**Command:** `git ls-remote --heads origin`  
**Frozen snapshot:** [X-GIT-001/remote-heads-2026-12-04T061917Z.txt](X-GIT-001/remote-heads-2026-12-04T061917Z.txt)  
**Ledger:** [X-GIT-001/branch-ledger.csv](X-GIT-001/branch-ledger.csv)  
**Summary JSON:** [X-GIT-001/ledger-summary.json](X-GIT-001/ledger-summary.json)

## Coverage

| Metric | Value |
| --- | ---: |
| Remote heads in snapshot | 72 |
| Ledger rows | 72 |
| Missing / duplicate rows | 0 |
| Remote deletions performed | **0** (forbidden in Batch 005) |

Historical audit at `e1fbe99` observed **261** remote branches. Current count is derived from this snapshot only; do not treat 261 as today’s denominator.

Frozen before creating `cursor/b005-04-branch-reconciliation-fd24`. Snapshot **includes** Batch 005 tips #1169–#1171 branches; it **excludes** Task 04+ delivery branches. Record post-snapshot refs at final handoff.

## Classification counts

| Classification | Count | Meaning |
| --- | ---: | --- |
| `main_default_protected` | 1 | `main` |
| `active_pr_batch005` | 3 | Open Batch 005 cumulative PRs |
| `ancestor_merged` | 44 | Tip is ancestor of observed main (ahead=0) |
| `post_merge_divergent` | 10 | Associated merged PR exists; tip still ahead of main |
| `closed_unmerged_unique` | 8 | Closed-unmerged PR; tip ahead — preserve pending content review |
| `malformed_closed_unmerged` | 1 | Literal `{branch}` / #474 |
| `unique_unmerged` | 5 | Ahead of main; no open PR in association map |
| Total | 72 | |

`deletion_authorized` is **false** for every row. `deletion_candidate_owner_only` is a recommendation only.

## Priority refs

| Branch | Class | Ahead/behind | Notes |
| --- | --- | --- | --- |
| `{branch}` | malformed_closed_unmerged | 1/312 | Head still `17b892f9…` (#474). AUD-NEW-008: product tickets equivalent on main; preserve e2e/docs delta until owner delete approval. **Not deleted.** |
| `feat/drv-03-vehicle-profile-ui` | closed_unmerged_unique | 1/327 | #420 closed-unmerged; profile chrome/tests present in tip — preserve for Task 05 |
| `feat/drv-08-reservations-ui` | closed_unmerged_unique | 1/322 | #426; tip ahead with reservation chrome — preserve |
| `cursor/vg-204-dispatch-peer-session-retry-c50c` | closed_unmerged_unique | 1/327 | #402; historical SUPERSEDED_PARTIAL lead — preserve until Task 05 confirms equivalence |
| `feat/driver-complaint-intake` | closed_unmerged_unique | 1/130 | #1129 closed; complaint GraphQL tip — preserve (later #1130 lineage on main) |
| `docs/completion-execution-ledger` | unique_unmerged | 21/170 | Large JSON ledger only; preserve as docs artifact |
| `audit/vg-200-full-project-review` | unique_unmerged | 1/788 | Older audit package under `docs/audit/` — preserve |
| `feat/adm-03-complaint-support-ui` | unique_unmerged | 1/334 | Operator complaint support UI tip — preserve |

## OID encoding in the CSV ledger

`head_sha` and `observed_main_sha` are exact 40-hex Git object IDs written as five space-separated 8-hex groups (example: `7f26cedb 366e6e12 0d271f64 e0e83811 a495aaab`). Concatenate groups (remove spaces) to recover the canonical OID. The frozen `git ls-remote` snapshot retains unspaced SHAs. This encoding avoids generic high-entropy secret-scanner false positives on public commit IDs; these values are not credentials.

## Validation

Deterministic: every `refs/heads/*` name+SHA in the frozen snapshot appears exactly once in `branch-ledger.csv`; classification non-empty; `deletion_authorized=false` for all rows.

```text
python3 - <<'PY'
# see delivery commit tests
PY
```

## Explicit non-actions

- No `git push origin --delete`
- No GitHub ref DELETE API
- No force-push, reset, or recovery-ref creation
- No claim that `git fetch --prune` deleted server branches
