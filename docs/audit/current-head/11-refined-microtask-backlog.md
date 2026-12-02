# 11 — Refined microtask backlog

**Audited SHA:** `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e`

## Rules

- Stable IDs preserved from `docs/programme/recovery-2026-12-02/` wherever possible.
- New audit-discovered tasks use `AUD-NEW-*` (do **not** renumber ENG/A-B/C/D/EF/X).
- Disposition values: IMPLEMENT | VERIFY | ALREADY_VERIFIED | SPLIT | SUPERSEDED | DISPROVEN | BLOCKED_EXTERNAL.
- No task authorizes duplicate implementation of verified work.
- Full field templates remain those in programme `16-task-index-and-sizing.md`.

## Counts

| Set | Count |
|---|---:|
| New audit tasks (`AUD-NEW-*`) | 12 |
| **Total refined rows (CSV index)** | **531** |

Provisional package claimed ~571. The CSV index lists **531** stable IDs (ENG + product checklist + CI + X + AUD-NEW). Programme docs 05–10 remain authoritative for narrative detail; do not silently renumber.

## Priority IMPLEMENT / BLOCKED additions from this audit

| ID | Finding | Disposition | Objective | Target | Effort |
|---|---|---|---|---|---|
| AUD-NEW-001 | F-SEC-001 | IMPLEMENT | Enforce operation-specific permissions on all Operations GraphQL controllers | `services/operations-service/.../api/graphql/*` | S |
| AUD-NEW-002 | F-SEC-002 | IMPLEMENT | Remove driver env Bearer/org fallback from private request paths | `apps/driver-web/src/lib/auth.ts and *-api.ts` | S |
| AUD-NEW-003 | F-DATA-001 | IMPLEMENT | Replace AtomicLong ticket reference with durable allocator | `OperationalTicketIntakeService.java + Flyway additive` | M |
| AUD-NEW-004 | F-CI-004 | IMPLEMENT | Expand Driver Web CI and package scripts | `driver-web-ci.yml + package.json` | M |
| AUD-NEW-005 | F-CI-003 | IMPLEMENT | Stop cancelling main SHA verification | `all workflows concurrency` | S |
| AUD-NEW-006 | F-CI-001 | IMPLEMENT | Fix Operator Web viewport/navigation Playwright failures | `apps/operator-web layout/nav + e2e` | M |
| AUD-NEW-007 | F-GOV-001 | BLOCKED_EXTERNAL | Owner enables branch protection/rulesets | `GitHub settings` | XS |
| AUD-NEW-008 | F-GIT-001 | VERIFY | Reconcile #474 unique e2e diffs then propose branch deletion | `PR #474 vs main e2e` | S |
| AUD-NEW-009 | F-FEAT-001 | IMPLEMENT | Profile-gate NoOp/LocalCapture adapters; explicit DISABLED messaging | `operations-service notification/ticket ports` | S |
| AUD-NEW-010 | F-DOC-001 | IMPLEMENT | Mark autonomous-execution checkpoint historical; link this audit | `docs/development/autonomous-execution/*` | XS |
| AUD-NEW-011 | R-010 | VERIFY | Prove page maxima on every Operations collection resolver | `operations GraphQL + stores` | M |
| AUD-NEW-012 | F-SEC-003 | VERIFY | Owner topology decision + multi-process BFF session tests | `auth-store.ts` | M |

## Engineering tasks (ENG-*) — disposition default VERIFY

All 91 ENG rows from programme 05 remain. Default disposition **VERIFY** on `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e` unless marked BLOCKED_EXTERNAL (VG-209 external evidence). Do not reimplement without failing reproduction.

## Product tasks

All A-B / C / D / EF checklist IDs from programme 06–09 remain with default **VERIFY** (especially `*-01` audit traces first). After VERIFY, promote individual rows to IMPLEMENT / ALREADY_VERIFIED / SUPERSEDED with file evidence.

## Explicit SUPERSEDED examples (do not re-land)

| Closed PR | Superseded by | Action |
|---|---|---|
| #417 | #421 | No reimplementation |
| #420 vehicle-*.ts | #419 driver-vehicle-api.ts | No reimplementation of alternate names |
| #402 | #422 | No reimplementation |
| #411 | main fencing tests | No reimplementation |
| #405 V60 migration name | V65 on main | No migration rewrite |
| #426 | main (ahead=0) | No reimplementation |
| #470 | main SAME files | No reimplementation |

## Machine index

See companion CSV generated below.
