# Single-agent branch protocol

Normative delivery rules for repository-connected agents. Supplements [AGENTS.md](../../../AGENTS.md) §5, [DEC-004](DECISIONS.md), and the recovery programme [future concurrency policy](../../programme/recovery-2026-12-02/02-git-pr-and-agent-history.md#7-future-concurrency-policy). Task `X-GIT-005` / #565.

## Goals

- One accountable agent, one active implementation task, and **at most one agent-active delivery PR** (AGENTS.md).
- Earlier cumulative tips may remain open only as **frozen ancestors** awaiting owner ordered merge commits; they are not parallel agent workstreams and must not receive competing agent pushes.
- No force-push, no direct push to `main`, no agent merge or auto-merge.
- Every tip has hosted CI + required review evidence before the owner merges with an **ordinary merge commit**.

## Branch

1. Refresh `origin/main` (`git fetch origin main --prune`) and record `git rev-parse origin/main`.
2. Validate the prospective name: `python3 .github/scripts/validate-branch-name.py "$branch"`.
3. Create a scoped branch from the latest green cumulative tip (or from refreshed `main` when starting a new batch): `git switch -c "$branch"`.
4. Prefer names such as `feat/…`, `fix/…`, `ci/…`, `docs/…`, or Cloud Agent `cursor/<task>-fd24`. Reject unresolved placeholders (`{branch}`, `$VAR`, `<id>`), whitespace and git-invalid refs (enforced by the validator and [branch-name.yml](../../../.github/workflows/branch-name.yml)).
5. Do not delete remote refs, rewrite shared history, or retarget another agent's branch without owner authorization.

## Commit

1. Inspect `git status` first; preserve unrelated and untracked work (including `apps/driver-web/AGENTS.md` when present).
2. One logical change per commit; no secrets, no forced skips, no weakened assertions.
3. Update the canonical tracker only for the assigned task; keep exactly one of `IN_PROGRESS` / `IMPLEMENTED` / `TESTING` / `PR_OPEN` across [TASKS.csv](TASKS.csv) (`validate_tracker.py` fails otherwise).
4. Record real SHAs only after they exist. Do not invent future merge hashes.

## Push

1. Push only the scoped branch: `git push -u origin "$branch"`.
2. Never push to `main`. Never `--force` / `--force-with-lease` (or any other history rewrite) on shared or cumulative delivery branches. Recover with ordinary commits or a new scoped branch that preserves ancestry; do not force-push even for recovery.
3. After push, verify the remote head: `git ls-remote origin "refs/heads/$branch"` matches the local tip.
4. Bounded retries are allowed for classified transient network or registry failures only.

## Pull request

1. Keep **at most one agent-active delivery PR**. When advancing a cumulative batch, mark the previous tip `VERIFIED` in the tracker (no longer agent-active) before opening the next tip PR; `validate_tracker.py` enforces a single `PR_OPEN` row.
2. Open that tip PR to `main` with [.github/pull_request_template.md](../../../.github/pull_request_template.md).
3. Each new cumulative tip must be a **descendant** of earlier frozen tips (earlier tips stay ancestors). Do not open a second agent-active PR, a competing PR for the same task, or a parallel agent PR outside the assigned cumulative chain.
4. Frozen ancestor PRs stay open only so the owner can merge them in order with ordinary merge commits; agents must not treat them as concurrent delivery workstreams.
5. Use `Refs #…` until full acceptance evidence exists. Do not close parent milestones or external gates (#64 / #520 / #527 / #535) from agent delivery alone.
6. Wait for applicable hosted checks (release candidate aggregate when scope is `full`) and Codex/review clean on the **exact tip SHA**.
7. Do not enable auto-merge. Do not approve your own work as the required independent review.

## Merge (owner only)

1. Owner creates an **ordinary merge commit** into `main` (no squash/rebase of a cumulative chain).
2. Merge earlier tips before later tips in the recorded order in [CHECKPOINT.md](CHECKPOINT.md).
3. After merge, agents may advance the next dependency-ready task from the new main tip; they still must not push to `main`.

## Machine checks that encode this protocol

| Check | Location |
| --- | --- |
| ≤1 active tracker task | `docs/development/completion/validate_tracker.py` |
| Branch name rejects templates / whitespace / invalid refs | `.github/scripts/validate-branch-name.py` + `tests/infrastructure/test-branch-name.py` |
| Hosted branch-name gate | `.github/workflows/branch-name.yml` |
| PR evidence sections | `.github/pull_request_template.md` (from #508) |

## Explicit non-goals

- Owner ruleset enforcement of branch-name / release-aggregate contexts remains [B-GOV](BLOCKERS.md).
- Remote deletion of historical malformed branches remains owner-authorized only.
- This protocol does not authorize production rollout, paid cloud apply, or external acceptance claims.
