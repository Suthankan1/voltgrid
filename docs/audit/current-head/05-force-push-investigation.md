# 05 — Force-push investigation and evidence limits

**Audited SHA:** `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e`
**Observation:** 2026-12-02T13:26:07Z

> **Current refresh (Batch 005 / X-GIT-003):** Historical REST-null OID limits below are preserved. Live GraphQL census over 506 historical PRs is [evidence/X-GIT-003-force-push-investigation.md](evidence/X-GIT-003-force-push-investigation.md) — **216** PRs / **1479** events with before/after OIDs known.


## Method

Used GitHub Issues timeline API (`head_ref_force_pushed` events) for all closed-unmerged PRs plus priority merged PRs. Did **not** infer force-push from changed head SHA alone.

## Confirmed events

| PR | Force-push events | First | Last | Actors |
|---:|---:|---|---|---|
| #322 | 19 | 2026-12-02T04:51:34Z | 2026-12-02T05:29:40Z | Suthankan1 |
| #422 | 19 | 2026-12-02T07:26:59Z | 2026-12-02T11:44:14Z | Suthankan1 |
| #319 | 18 | 2026-12-02T04:49:51Z | 2026-12-02T05:29:35Z | Suthankan1 |
| #308 | 17 | 2026-12-02T04:45:45Z | 2026-12-02T05:29:29Z | Suthankan1 |
| #334 | 15 | 2026-12-02T04:59:53Z | 2026-12-02T05:29:13Z | Suthankan1 |
| #337 | 12 | 2026-12-02T05:04:38Z | 2026-12-02T05:29:45Z | Suthankan1 |
| #459 | 11 | 2026-12-02T08:23:33Z | 2026-12-02T11:52:48Z | Suthankan1 |
| #460 | 11 | 2026-12-02T08:28:40Z | 2026-12-02T11:53:05Z | Suthankan1 |
| #340 | 9 | 2026-12-02T05:04:42Z | 2026-12-02T05:29:18Z | Suthankan1 |
| #342 | 9 | 2026-12-02T05:07:27Z | 2026-12-02T05:29:24Z | Suthankan1 |
| #395 | 8 | 2026-12-02T07:08:22Z | 2026-12-02T07:30:30Z | Suthankan1 |
| #462 | 7 | 2026-12-02T08:37:00Z | 2026-12-02T11:53:21Z | Suthankan1 |
| #359 | 5 | 2026-12-02T05:16:25Z | 2026-12-02T05:29:51Z | Suthankan1 |
| #402 | 4 | 2026-12-02T07:08:01Z | 2026-12-02T07:22:07Z | Suthankan1 |
| #366 | 3 | 2026-12-02T05:28:13Z | 2026-12-02T05:29:56Z | Suthankan1 |
| #419 | 2 | 2026-12-02T07:25:04Z | 2026-12-02T07:26:56Z | Suthankan1 |
| #411 | 1 | 2026-12-02T07:16:44Z | 2026-12-02T07:16:44Z | Suthankan1 |
| #417 | 1 | 2026-12-02T07:22:58Z | 2026-12-02T07:22:58Z | Suthankan1 |
| #421 | 1 | 2026-12-02T07:24:35Z | 2026-12-02T07:24:35Z | Suthankan1 |
| #426 | 1 | 2026-12-02T07:31:08Z | 2026-12-02T07:31:08Z | Suthankan1 |

Raw: `_raw/force-push-events.json`.

## Evidence limits

1. Timeline payloads returned `before`/`after` as **null** — unreachable SHAs not recoverable from this API alone.
2. Organization audit log access was **not** available to this agent session.
3. Local reflogs exist on this workstation for some worktrees under `/private/tmp/vg-*` and antigravity worktrees; they are incomplete relative to all historical agent machines.
4. Therefore: force-push **occurrence** is Confirmed; **exact lost commit sets** remain Partially Unknown.

## Disposition

- F-GIT-002 OPEN_WITH_LIMITS.
- Policy going forward: no force-push; one agent; rebase via new commits or explicit owner-approved recovery only.
