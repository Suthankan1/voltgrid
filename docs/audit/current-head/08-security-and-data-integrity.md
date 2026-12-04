# 08 — Security and data-integrity findings
**Audited SHA:** `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e`  
**Observation:** 2026-12-02T13:26:07Z

Each finding: ID, severity, confidence, path, method/line, actual behavior, reproduction, impact, root cause, fix, dependencies, disposition.

> **Current dispositions (Batch 005 / X-DOC-003):** The OPEN / BLOCKED_EXTERNAL labels in the sections below are the **historical** 2026-12-02 audit baseline. Do not treat them as live state. The live evidence-backed matrix is [evidence/X-DOC-003-finding-dispositions.md](evidence/X-DOC-003-finding-dispositions.md) (+ CSV), audited against main `7f26cedb366e6e120d271f64e0e83811a495aaab`.

## F-GOV-001 — main unprotected / empty rulesets
- **Severity:** Critical
- **Confidence:** Confirmed
- **Source path:** `GitHub branch protection API`
- **Method/line:** GET /branches/main
- **Actual:** protected:false; rulesets=[]
- **Reproduction/test:** gh api repos/Suthankan1/voltgrid/branches/main
- **Impact:** PRs merge without required checks
- **Root cause:** No rulesets configured
- **Recommended fix:** Owner enables rulesets with required checks
- **Dependencies:** CI-009
- **Disposition:** OPEN

## F-GOV-002 — Merge before final Operator Web CI
- **Severity:** Critical
- **Confidence:** Confirmed
- **Source path:** `PR #459/#460 timelines`
- **Method/line:** mergedAt vs run completion
- **Actual:** #459 merged 11:52:55Z; run 46875552210 failed ~12:03:30Z. #460 merged 11:53:11Z; run 46875596714 failed ~12:03:55Z
- **Reproduction/test:** gh pr view 459/460; gh run view
- **Impact:** Failed browser tests not gating merge
- **Root cause:** No required status checks
- **Recommended fix:** Branch protection + immutable head checks
- **Dependencies:** F-GOV-001
- **Disposition:** OPEN

## F-CI-001 — Operator Web viewport/navigation browser failures
- **Severity:** High
- **Confidence:** Confirmed
- **Source path:** `apps/operator-web/e2e/*`
- **Method/line:** Playwright CI logs
- **Actual:** Sidebar/Diagnostics outside viewport; 36 pass / 4 fail on multiple PR runs
- **Reproduction/test:** pnpm test:e2e at failing viewport
- **Impact:** Release-quality UX regression
- **Root cause:** Layout/scroll/overflow (not confirmed fixed on current main for Operator Web path of docs-only commit)
- **Recommended fix:** Reproduce and fix layout; do not force-click
- **Dependencies:** CI-004
- **Disposition:** OPEN

## F-CI-002 — CodeQL Maven Central HTTP 429
- **Severity:** Medium
- **Confidence:** Confirmed
- **Source path:** `.github/workflows/codeql.yml`
- **Method/line:** run 46875465045 log
- **Actual:** 429 resolving spring-boot-maven-plugin:4.1.3
- **Reproduction/test:** inspect run log
- **Impact:** False CI red; flaky security gate
- **Root cause:** Rate limit / cache/retry gaps
- **Recommended fix:** Harden Maven cache/retry without masking real failures
- **Dependencies:** CI-005
- **Disposition:** OPEN

## F-CI-003 — Main push runs cancelled by concurrency
- **Severity:** High
- **Confidence:** Confirmed
- **Source path:** `.github/workflows/*.yml`
- **Method/line:** concurrency cancel-in-progress:true
- **Actual:** 45 cancelled in latest 100 runs sample; 15 cancelled per CodeQL/Operator/Security on main
- **Reproduction/test:** gh run list --branch main
- **Impact:** Intermediate main SHAs lack completed verification
- **Root cause:** cancel-in-progress on github.ref for main
- **Recommended fix:** Do not cancel main SHA verification; use SHA-keyed groups
- **Dependencies:** CI-006
- **Disposition:** OPEN

## F-CI-004 — Driver Web CI insufficient
- **Severity:** High
- **Confidence:** Confirmed
- **Source path:** `.github/workflows/driver-web-ci.yml; apps/driver-web/package.json`
- **Method/line:** workflow+scripts read
- **Actual:** CI runs only `pnpm test`; package.json has no lint/typecheck/e2e/a11y scripts
- **Reproduction/test:** read workflow
- **Impact:** Driver regressions can merge without lint/build/e2e
- **Root cause:** Minimal workflow
- **Recommended fix:** Add frozen install already present; add lint/tsc/build/e2e/a11y
- **Dependencies:** CI-007
- **Disposition:** OPEN

## F-GIT-001 — Malformed PR branch `{branch}`
- **Severity:** Medium
- **Confidence:** Confirmed
- **Source path:** `PR #474`
- **Method/line:** headRefName
- **Actual:** literal `{branch}`; ahead=1 behind=48; product tickets UI SAME on main; e2e diffs remain
- **Reproduction/test:** gh pr view 474
- **Impact:** Automation hygiene; possible unique e2e fixture changes
- **Root cause:** Unresolved template substitution
- **Recommended fix:** Reconcile e2e diffs; add branch-name validation; delete only after approval
- **Dependencies:** X-GIT-*
- **Disposition:** OPEN

## F-GIT-002 — Repeated head_ref_force_pushed events
- **Severity:** High
- **Confidence:** Confirmed
- **Source path:** `PR timelines`
- **Method/line:** issues/*/timeline event=head_ref_force_pushed
- **Actual:** 20 priority/closed PRs with force-push events; up to 19 events/PR; actor Suthankan1; before/after SHAs null in API payload
- **Reproduction/test:** gh api .../timeline
- **Impact:** Unreachable commits may exist; audit of lost unique work incomplete without before/after SHAs
- **Root cause:** Agent rebase/force-push workflow
- **Recommended fix:** Ban force-push; recover via reflog where available; org audit log if accessible
- **Dependencies:** X-GIT-*
- **Disposition:** OPEN_WITH_LIMITS

## F-DOC-001 — Stale autonomous execution checkpoint
- **Severity:** High
- **Confidence:** Confirmed
- **Source path:** `docs/development/autonomous-execution/*`
- **Method/line:** content vs GitHub
- **Actual:** checkpoint cites main 64293662 and open #419/#421/#422; current main e1fbe99; those PRs merged
- **Reproduction/test:** read programme-status.md
- **Impact:** Agents may restart from wrong base
- **Root cause:** Docs not updated after merges
- **Recommended fix:** Mark historical; point to this audit package
- **Dependencies:** X-DOC-*
- **Disposition:** OPEN

## F-SEC-001 — Operations GraphQL org check without operation permissions
- **Severity:** Critical
- **Confidence:** Confirmed
- **Source path:** `services/operations-service/.../OperationalTicketGraphQlController.java:166-191`
- **Method/line:** authorizedOrganization()
- **Actual:** Checks auth + activeOrganizationId match only; JWT roles extracted in JwtTokenValidator but unused at controller
- **Reproduction/test:** GraphQL call as member lacking ticket permission
- **Impact:** Any org member may perform sensitive ticket/fraud/SLA mutations if authenticated to org
- **Root cause:** Missing permission matrix enforcement at resolver
- **Recommended fix:** Enforce role×operation matrix; integration tests
- **Dependencies:** ENG-202-08,A-B-SEC02-*
- **Disposition:** OPEN

## F-SEC-002 — Driver API clients fall back to env STATION_GRAPHQL_AUTHORIZATION
- **Severity:** Critical
- **Confidence:** Confirmed
- **Source path:** `apps/driver-web/src/lib/auth.ts:263-276 and *-api.ts`
- **Method/line:** getAuthHeaders / authHeaders helpers
- **Actual:** If session absent, env Bearer used; many routes use DRIVER_ORGANIZATION_ID env instead of session tenant
- **Reproduction/test:** Call private driver routes without session with env set
- **Impact:** Misconfiguration can authorize as shared service identity; tenant confusion
- **Root cause:** Dev convenience fallback left in production paths
- **Recommended fix:** Fail closed without session for private routes; remove env auth from request path
- **Dependencies:** C-DRV01-*,ENG-202-*
- **Disposition:** OPEN

## F-SEC-003 — BFF session store is directory/memory, not multi-replica safe by default
- **Severity:** High
- **Confidence:** Confirmed
- **Source path:** `apps/operator-web/src/lib/auth-store.ts; auth.ts`
- **Method/line:** createDirectoryAuthStore / memory fallback
- **Actual:** Per-file JSON under directory; process-local refresh locks; memory if dir unset
- **Reproduction/test:** Two processes racing refresh/logout
- **Impact:** Session inconsistency across replicas
- **Root cause:** No managed Redis/DB session service
- **Recommended fix:** Owner topology decision + tests
- **Dependencies:** ENG-202-06,R-012
- **Disposition:** OPEN

## F-DATA-001 — Ticket reference uses process-local AtomicLong
- **Severity:** High
- **Confidence:** Confirmed
- **Source path:** `OperationalTicketIntakeService.java:30,120-126; V8 migration UNIQUE(org,reference)`
- **Method/line:** nextReference()
- **Actual:** AtomicLong starts at 1 each JVM; DB unique may cause intake failures after restart/multi-instance
- **Reproduction/test:** Restart service; create ticket; or two instances
- **Impact:** Duplicate reference collisions / failed intakes
- **Root cause:** Non-durable sequence
- **Recommended fix:** DB sequence / table allocator; concurrent IT
- **Dependencies:** D-OPS02-*
- **Disposition:** OPEN

## F-FEAT-001 — Runtime NoOp/LocalCapture notification adapters
- **Severity:** Medium
- **Confidence:** Confirmed
- **Source path:** `NoOpOperationalTicketNotificationPort.java; LocalCaptureNotificationAdapter.java`
- **Method/line:** @Component wiring
- **Actual:** NoOp ticket notifications and LocalCapture delivery are Spring components
- **Reproduction/test:** Create ticket; observe no external notify
- **Impact:** Silent non-delivery if mistaken for production notify
- **Root cause:** Foundation placeholders registered as default beans
- **Recommended fix:** Profile-gate; explicit DISABLED operator messaging; real adapters later
- **Dependencies:** D-OPS03-*
- **Disposition:** OPEN

## F-REL-001 — No live production AWS environment
- **Severity:** Critical
- **Confidence:** Confirmed
- **Source path:** `README.md`
- **Method/line:** doc
- **Actual:** AWS dev retired; ECR/ECS jobs removed; Terraform remains
- **Reproduction/test:** read README
- **Impact:** Cannot claim production deployed
- **Root cause:** Intentional cost retirement
- **Recommended fix:** Owner-approved topology before provision
- **Dependencies:** R-015
- **Disposition:** BLOCKED_EXTERNAL

## Risk register reconciliation (R-001–R-018)

| Risk | Disposition at current SHA |
|---|---|
| R-001 | CONFIRMED → F-GOV-001 |
| R-002 | CONFIRMED → F-GOV-002 |
| R-003 | CONFIRMED → F-CI-001 (not re-proven fixed; docs commit did not run Operator e2e) |
| R-004 | CONFIRMED → F-CI-002 |
| R-005 | CONFIRMED → F-CI-003 |
| R-006 | CONFIRMED → F-GIT-001 |
| R-007 | CONFIRMED → F-DOC-001 |
| R-008 | CONFIRMED (issue state ≠ acceptance) |
| R-009 | ELEVATED TO CONFIRMED → F-SEC-001 |
| R-010 | PARTIALLY SUPERSEDED — bounds exist in several stores; residual VERIFY tasks remain |
| R-011 | CONFIRMED → F-DATA-001 |
| R-012 | CONFIRMED → F-SEC-003 |
| R-013 | ELEVATED TO CONFIRMED → F-SEC-002 |
| R-014 | CONFIRMED → F-FEAT-001 |
| R-015 | CONFIRMED → F-REL-001 |
| R-016 | CONFIRMED-DOC — README vs commercial catalogue mismatch |
| R-017 | CONFIRMED — historical audit dossiers stale vs current tip |
| R-018 | EXTERNAL-GATE unchanged |
