# X-GIT-005 — Single-agent branch protocol

**Task:** X-GIT-005 / [#565](https://github.com/Suthankan1/voltgrid/issues/565)  
**Observation UTC:** 2026-12-04T08:35:00Z  
**Parent tip (X-GIT-004 green):** `fd4ff8147e7d929ca1c9616b6fe297b3ec7c28e5`  
**Observed main:** `7f26cedb366e6e120d271f64e0e83811a495aaab`  
**Normative doc:** [SINGLE-AGENT-BRANCH-PROTOCOL.md](../../../development/completion/SINGLE-AGENT-BRANCH-PROTOCOL.md)  
**Credits:** Programme §7 concurrency policy; [DEC-004](../../../development/completion/DECISIONS.md); PR template via [#508](https://github.com/Suthankan1/voltgrid/pull/508); branch-name automation via [#511](https://github.com/Suthankan1/voltgrid/pull/511) / X-GIT-004

## Acceptance criteria

| Criterion | Evidence |
| --- | --- |
| One active task | Protocol §Commit/PR; `validate_tracker.py` rejects >1 of `IN_PROGRESS`/`IMPLEMENTED`/`TESTING`/`PR_OPEN`. Live ledger at parent tip: exactly one `PR_OPEN`. |
| No force-push | Protocol §Push; AGENTS.md §5; Batch 005 agent has not force-pushed (X-GIT-003 census is historical only). |
| No direct main push | Protocol §Push/Merge; agents push scoped branches only; owner merges with ordinary merge commits. |
| Exact branch / commit / push / PR / merge rules | Written in [SINGLE-AGENT-BRANCH-PROTOCOL.md](../../../development/completion/SINGLE-AGENT-BRANCH-PROTOCOL.md). |

## Source trace

| Source | Role |
| --- | --- |
| `docs/programme/recovery-2026-12-02/02-git-pr-and-agent-history.md` §7 | Original concurrency policy requirements |
| `docs/programme/recovery-2026-12-02/10-cross-cutting-engineering-tasks.md` X-GIT-005 | Task statement |
| `docs/development/completion/README.md` | Operational start-here rules |
| `AGENTS.md` §5 | Contributor/agent git delivery invariants |
| `validate_tracker.py` | Machine single-active-task invariant |
| `.github/scripts/validate-branch-name.py` | Branch naming gate |
| `.github/pull_request_template.md` | PR evidence template (#508) |

## Local verification (parent tip)

```text
python3 docs/development/completion/validate_tracker.py
# Validated 600 tasks; … PR_OPEN: 1 …

python3 tests/infrastructure/test-branch-name.py -v
# 4 passed, 0 failed, 0 skipped
```

## Limits

- Ruleset still may omit branch-name / release-aggregate required contexts ([B-GOV](../../../development/completion/BLOCKERS.md)).
- Protocol is documentation + existing machine checks; it does not change GitHub admin settings.
- Cumulative Batch 005 PRs intentionally remain open until the owner merges in order; “one active task” refers to the agent’s current delivery tip, while earlier tips stay `VERIFIED` awaiting merge.
