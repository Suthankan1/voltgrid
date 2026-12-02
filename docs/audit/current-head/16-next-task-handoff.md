# 16 — Exact next-task handoff

**Audited SHA:** `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e`  
**Audit branch/PR:** `audit/current-head-reconciliation` (this package)

## STOP

Do **not** start product implementation until the owner explicitly approves this audit and backlog.

## After approval — first authorized implementation task

**Recommended Task 1:** `AUD-NEW-007` (owner admin) enable branch protection/rulesets using the plan in `06-ci-and-merge-timeline.md`, **then** agent Task 1 software: `AUD-NEW-005` — stop cancelling main SHA verification.

If the owner prefers a pure code-first defect: **`AUD-NEW-002`** (F-SEC-002 driver auth env fallback) is the highest-severity software fix that does not require GitHub admin.

### Task card template for AUD-NEW-002 (if selected)

| Field | Value |
|---|---|
| ID | AUD-NEW-002 |
| Finding | F-SEC-002 |
| Objective | Private driver routes must use session-derived Authorization + tenant only; no `STATION_GRAPHQL_AUTHORIZATION` / env-org fallback on request path |
| Files | `apps/driver-web/src/lib/auth.ts`, `apps/driver-web/src/lib/*-api.ts`, affected `app/**/page.tsx` |
| Dependencies | None for fail-closed removal; OIDC session path already present via #421 |
| Acceptance | Unauthenticated private calls fail closed; session tenant used; tests cover env-set-without-session denial |
| Tests | Add/extend node:test + any existing driver auth tests; run `pnpm test` and build |
| Estimate | S–M |
| Branch | `fix/aud-new-002-driver-auth-fail-closed` |
| PR policy | One task; wait for CI; no force-push; no merge without required checks once rulesets exist |

## Handoff checklist for the next agent session

1. Read this entire `docs/audit/current-head/` package.  
2. Confirm `git rev-parse HEAD` still matches approved audit SHA or re-base audit notes if main moved.  
3. Execute exactly one approved task.  
4. Update ledger with commit/PR/CI evidence.  
5. Stop for review.

One agent. One task. One verified change.
