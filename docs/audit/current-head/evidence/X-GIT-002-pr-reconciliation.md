# X-GIT-002 — Pull request reconciliation

**Task:** X-GIT-002 / [#562](https://github.com/Suthankan1/voltgrid/issues/562)  
**Observation UTC:** 2026-12-04T07:01:01Z  
**Observed main:** `7f26cedb366e6e120d271f64e0e83811a495aaab`  
**Ledger:** [X-GIT-002/pr-ledger.csv](X-GIT-002/pr-ledger.csv)  
**Summary:** [X-GIT-002/ledger-summary.json](X-GIT-002/ledger-summary.json)

## Coverage denominators

| Scope | Count |
| --- | ---: |
| PRs retrieved (paginated `state=all`) | **511** (numbers 1…1173; not contiguous) |
| Metadata rows in ledger | **511/511** |
| Historical frozen census (`pr_number < 1169`) | **506** |
| Batch 005 post-cutoff (excluded from historical totals) | **5** (#1169–#1173) |
| Open / merged / closed-unmerged (all retrieved) | **5 / 477 / 29** |
| Deep/priority inspection | **31** |
| Metadata-only (title/state/head/merge fields) | **480** |

Exhaustive per-PR commit lists, full patch reviews, review threads and check-run archives were **not** re-fetched for every historical PR. Those 480 rows are classified from authenticated metadata plus prior audit evidence where IDs match. Missing logs/objects are not fabricated.

## Cutoff

Batch 005 delivery PRs `#1169`–`#1173` are recorded in the ledger with `census_scope=batch005_post_cutoff` and are **excluded** from the frozen historical 506-PR census totals. At handoff, any newer PRs are reported separately.

## Classification highlights

| Classification | Count | Notes |
| --- | ---: | --- |
| `merged` | 475 | Ordinary merged PRs |
| `merged_merge_before_ci` | 2 | #459/#460 (F-GOV-002) |
| `closed_unmerged` (+ tip) | 17 | Preserve tips; content review as needed |
| `superseded` / `_partial` / by-replacement | 11 | Historical priority leads |
| `unique_partial_malformed_branch` | 1 | #474 / `{branch}` |
| `active_batch005` | 4 | #1169–#1171, #1173 |
| `superseded_delivery` | 1 | #1172 → use #1173 |

## Priority closed-unmerged (historical leads)

| PR | Classification | Disposition |
| ---: | --- | --- |
| #474 | `unique_partial_malformed_branch` | Retain `{branch}`; AUD-NEW-008 equivalent product assertions; e2e/docs delta preserved |
| #470 | `superseded` | Product files SAME on main |
| #436 | `superseded_partial` | UI SAME; test drift possible |
| #426 | `superseded` | Historically ahead=0 |
| #420 | `superseded_by_419` | Naming replaced on main |
| #417 | `superseded` | Replaced by #421 |
| #411/#405/#402 | `superseded` | Station fencing / version / peer dispatch on main |
| #400/#395 | `superseded_partial` | Core policy SAME; residual DIFF possible |
| #1129 | `superseded_by_1130` | Complaint intake closed; later merge lineage |

## Batch 004 / 005 delivery PRs

Batch 004 `#1158`–`#1168` are **merged**; merge commits checked for `#1147+` sample are `reachable_from_main` where verified. Batch 005 `#1169`–`#1171` and `#1173` are **active** cumulative deliveries. `#1172` is **superseded_delivery** (do not merge).

## OID encoding

`head_sha` and `merge_commit_sha` use spaced 8-hex groups (exact public Git object IDs). Not credentials.

## Explicit non-actions

- No merge / reopen / close of historical PRs by the agent  
- No cherry-pick of unverified historical patches  
- No execution of untrusted old PR code  

## Validation

Every retrieved PR number appears exactly once; state totals 5+477+29=511; historical 506 + batch005 5 = 511.
