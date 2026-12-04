# X-GIT-003 — Force-push history investigation

**Task:** X-GIT-003 / [#563](https://github.com/Suthankan1/voltgrid/issues/563)  
**Observation UTC:** 2026-12-04T07:35:00Z  
**Observed main:** `7f26cedb366e6e120d271f64e0e83811a495aaab`  
**Census scope:** X-GIT-002 historical PRs (`pr_number < 1169`) — **506** PRs scanned  
**Ledgers:** [force-push-events.csv](X-GIT-003/force-push-events.csv), [force-push-by-pr.csv](X-GIT-003/force-push-by-pr.csv), [ledger-summary.json](X-GIT-003/ledger-summary.json)

## Method

1. Used GitHub GraphQL `HeadRefForcePushedEvent` nodes (filter by `__typename`).  
2. Did **not** trust GraphQL `timelineItems.totalCount` with `itemTypes` (inflated / unfiltered).  
3. Did **not** infer force-push from changed head SHAs alone.  
4. Reconciled against historical REST timeline evidence at `e1fbe99` ([05-force-push-investigation.md](../05-force-push-investigation.md), `_raw/force-push-events.json`) which confirmed **20** PRs and **null** before/after in REST payloads.  
5. Org audit log: **unavailable** (`404`).  
6. Local reflogs: cloud-agent session only; no owner workstation reflogs.  
7. **No** force-push, reset, rebase, recovery-ref creation, or history rewrite by this agent.

## Results

| Metric | Value |
| --- | ---: |
| Historical PRs scanned | 506 |
| PRs with ≥1 confirmed `HeadRefForcePushedEvent` | **216** |
| Confirmed events | **1479** |
| Events with `before_oid` known | **1479** (0 UNKNOWN) |
| Events with `after_oid` known | **1479** (0 UNKNOWN) |
| Duplicate event IDs | 0 |

### Versus historical audit (2026-12-02)

| Item | Historical (`e1fbe99`) | This refresh |
| --- | --- | --- |
| PRs with confirmed FP | 20 (priority/closed sample) | 216 / 506 historical census |
| before/after OIDs | REST timeline **null** → UNKNOWN | GraphQL returns OIDs for all 1479 events |
| Lost-commit impact | Unknown | OIDs known; sample before commits **fetchable** from GitHub; none of 10 sampled before OIDs are ancestors of observed main |

Occurrence remains **Confirmed**. Exact “unique work lost forever” is **not** proven: before OIDs exist as fetchable commits in sampled cases, but full content equivalence vs main was not exhaustively reviewed for all 1479 events (out of scope; link unique tips to existing tasks / Task 05).

## Sample before-OID reachability

See [before-oid-sample-reachability.json](X-GIT-003/before-oid-sample-reachability.json). Ten top-PR sample before commits: `git fetch origin <oid>` succeeded; objects are commits; **not** ancestors of observed main.

## Evidence limits (explicit)

- Organization audit log: **unavailable**  
- Historical agent/workstation reflogs: **unavailable** in this cloud clone  
- Full patch-by-patch recovery of every replaced tip: **not performed** (read-only inventory)  
- Batch 005 PRs (`≥1169`) excluded from this frozen historical scan (none expected; sample #1173 had 0 FP events in earlier probe)

## Policy

Preserve repository rule: **no force-push**. Cumulative Batch 005 deliveries use ordinary commits only. Owner-approved recovery only if unique work must be restored from a known before OID.

## OID encoding

CSV OID fields use spaced 8-hex groups (public Git object IDs, not credentials).

## Validation

- Event IDs unique  
- Per-PR counts sum to 1479  
- 506 PR rows in `force-push-by-pr.csv` match historical census size  
- No remote deletion / force-push by agent

## Hosted CI note (2026-12-04)

Release run [47291073130](https://github.com/Suthankan1/voltgrid/actions/runs/47291073130) classified scope as `full` because evidence includes non-Markdown/CSV files under `docs/` (`.json`, `.txt`). `authorization-flow` failed once on Maven Central **HTTP 429** resolving `graphql-java:25.2` while building `station-service` inside the harness (`AuthorizationFlowE2ETests`). This is a classified transient dependency throttle (same class as F-CI-002 / X-CI-007), not an application defect in this docs audit. Retrying the candidate tip without code changes to the services.

