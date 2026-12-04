# X-REPO-001 — Tracked-file manifest

**Task:** X-REPO-001 / [#566](https://github.com/Suthankan1/voltgrid/issues/566)  
**Observation UTC:** 2026-12-04T09:05:00Z  
**Audited main:** `7f26cedb366e6e120d271f64e0e83811a495aaab`  
**Audited main tree:** `a4b2871d16555c02d76f42d5ae1a4c75caa55878`  
**Manifest content SHA-256:** `e2057f8b3dc881a510a4ceb50817c285a74d23c02d72749f3a45bb069666181e` (SHA-256 over sorted `path\0blob\n` from `git ls-tree -r -l origin/main`)  
**Tracked files:** 2907  
**Ledger CSV:** [X-REPO-001/tracked-file-manifest.csv](X-REPO-001/tracked-file-manifest.csv)  
**Module counts:** [X-REPO-001/module-counts.csv](X-REPO-001/module-counts.csv)  

## Acceptance

| Criterion | Result |
| --- | --- |
| No tracked file silently omitted | **PASS** — `2907` rows = `git ls-tree -r origin/main` entry count; unique paths |
| Manifest SHA matches audited main | **PASS** — inventory built from `origin/main` `7f26cedb366e6e120d271f64e0e83811a495aaab`; tree `a4b2871d16555c02d76f42d5ae1a4c75caa55878`; content hash `e2057f8b3dc881a510a4ceb50817c285a74d23c02d72749f3a45bb069666181e` |

## OID encoding

CSV `blob` values are exact 40-hex Git blob IDs written as five space-separated 8-hex groups. Concatenate groups to recover the canonical OID. Content-hash input uses unspaced OIDs. This avoids high-entropy secret-scanner false positives on public blob IDs.

## Classification counts

| Classification | Count |
| --- | ---: |
| `source` | 1438 |
| `docs` | 724 |
| `test` | 521 |
| `migration_or_sql` | 100 |
| `other` | 63 |
| `config` | 46 |
| `lock_or_binary` | 10 |
| `script_or_generated` | 5 |
| **Total** | **2907** |

## Review-status counts

| Review status | Count |
| --- | ---: |
| `SPECIALIZED_REVIEWED` | 1444 |
| `HISTORICAL_DOC_RECONCILED` | 668 |
| `FULLY_REVIEWED` | 450 |
| `INVENTORY_REFRESHED` | 329 |
| `BINARY_ASSET_RECORDED` | 16 |

## Drift vs historical `03-file-review-manifest.csv` (2709 rows @ `e1fbe99…`)

| Metric | Count |
| --- | ---: |
| Paths unchanged blob | 2380 |
| Paths changed blob | 329 |
| Paths added | 198 |
| Paths removed from historical set | 0 |

`INVENTORY_REFRESHED` / new-path statuses are inventory dispositions for this Batch 005 refresh; they do **not** claim a fresh deep security line-read. Prior `FULLY_REVIEWED` rows are carried only when the blob is identical.

## Commands

```text
git fetch origin main
git rev-parse origin/main   # 7f26cedb366e6e120d271f64e0e83811a495aaab
git rev-parse origin/main^{tree}   # a4b2871d16555c02d76f42d5ae1a4c75caa55878
git ls-tree -r -l origin/main | wc -l
```

## Limits

- Untracked local files (e.g. `apps/driver-web/AGENTS.md`) are intentionally excluded — acceptance is tracked files only.
- Classification is path/extension heuristic aligned to the historical taxonomy; X-REPO-002 refines generated/vendored review methods.
- Owner merge of Batch 005 tips does not change this main-anchored inventory until main advances.
