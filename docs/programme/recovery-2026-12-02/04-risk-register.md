# 04 — Risk register and source-review leads

## Confidence rules

This register intentionally separates direct GitHub evidence from source-review leads.

- **CONFIRMED-GITHUB:** directly observed from GitHub metadata, a workflow log or a repository document.
- **CONFIRMED-DOC:** directly stated by a current or historical repository document, but may need source verification.
- **SOURCE-LEAD:** raised by sampled source inspection; must be reproduced against a full local checkout.
- **CONFLICTING:** existing documentation or later work suggests the issue may already have been fixed.
- **EXTERNAL-GATE:** cannot be closed by code alone.

No finding should be promoted to confirmed solely because it appears in this document.

## R-001 — Main has no branch protection or rulesets

**Confidence:** CONFIRMED-GITHUB  
**Severity:** Critical delivery-governance risk  
**Evidence:** baseline branch metadata returned `protected: false`; rulesets endpoint returned `[]`.

**Impact:** PRs can be merged without a stable set of required checks/reviews. The observed merge-before-final-CI examples demonstrate this is not theoretical.

**Required work:** owner-approved branch protection/ruleset configuration, required checks, review policy, conversation resolution, force-push/delete restrictions and signed release policy. Do not change repository administration settings as part of the documentation-only phase.

## R-002 — PR merge happened before final Operator Web CI completion

**Confidence:** CONFIRMED-GITHUB  
**Severity:** Critical quality-gate risk  
**Evidence:**
- PR #460 merged 11:53:11Z; run #46875596714 began 11:53:07Z and failed around 12:03:55Z.
- PR #459 merged 11:52:55Z; run #46875552210 began 11:52:51Z and failed around 12:03:30Z.

**Impact:** the final verification result was not available at merge time. The owner must determine whether other earlier checks passed, but the final failed run was not a pre-merge gate.

**Required work:** branch protection, immutable PR-head verification, required-check enforcement and merge audit.

## R-003 — Repeated Operator Web viewport/navigation regression

**Confidence:** CONFIRMED-GITHUB  
**Severity:** High user-experience and release-quality risk  
**Evidence:** two PR runs had 36 passing and four failing browser tests. Playwright reported sidebar and Diagnostics controls outside the viewport. See #46875596714 and #46875552210.

**Required work:** inspect traces, reproduce, fix responsive layout/scroll behavior, preserve accessibility and add regression coverage.

## R-004 — CodeQL Java build susceptible to Maven Central 429

**Confidence:** CONFIRMED-GITHUB  
**Severity:** Medium CI reliability risk  
**Evidence:** #46875465045 failed resolving Spring Boot Maven plugin 4.1.3 with HTTP 429.

**Required work:** cache/retry/backoff and concurrency tuning; do not mask actual compilation or CodeQL errors.

## R-005 — Main verification runs cancelled during rapid pushes

**Confidence:** CONFIRMED-GITHUB  
**Severity:** High delivery-evidence risk  
**Evidence:** latest 100 run sample contained 16 cancelled main push runs in each of Operator Web CI, CodeQL and Security Scanning.

**Required work:** revise concurrency groups and distinguish cancelled/incomplete from passed.

## R-006 — Malformed branch template reached GitHub

**Confidence:** CONFIRMED-GITHUB  
**Severity:** Medium automation hygiene risk  
**Evidence:** PR #474 used literal branch `{branch}`.

**Required work:** identify branch-creation automation, validate rendered branch names, test template substitution and reconcile the PR's unique changes before deleting the branch.

## R-007 — Stale autonomous execution checkpoint

**Confidence:** CONFIRMED-DOC + CONFIRMED-GITHUB  
**Severity:** High coordination risk  
**Evidence:** programme-status and execution-checkpoint refer to main `642936624a70af021a6ed0de82252af1ae819444` and show #419/#421/#422 in flight. Current main is `d38504df3e05752bfadb2768178c52ad897d833e`; current PR metadata shows #419, #421 and #422 merged.

**Required work:** rebuild the execution checkpoint from actual current main and PR metadata. Preserve the historical version in Git.

## R-008 — GitHub issue state does not reliably represent feature acceptance

**Confidence:** CONFIRMED-DOC  
**Severity:** High planning/acceptance risk  
**Evidence:** issue #4 explicitly says it is a tracking issue, not evidence of completion; its acceptance criteria remain unchecked and later reconciliation describes remaining acceptance. Issue #16 contains post-merge acceptance reconciliation that reopens remaining requirements, while the API snapshot returned it closed. The feature catalogue labels multiple foundations as acceptance pending.

**Required work:** separate administrative GitHub issue state from software implementation, verification, owner acceptance and external release acceptance. Do not close or reopen issues automatically.

## R-009 — Operations role enforcement may be incomplete

**Confidence:** SOURCE-LEAD / CONFLICTING  
**Severity:** Potentially critical authorization risk  
**Sampled paths:** `services/operations-service/src/main/java/com/voltgrid/operations/api/security/OperatorApiSecurityFilter.java` and GraphQL controllers including `OperationalTicketGraphQlController.java`, `NotificationGraphQlController.java`, `ComplaintGraphQlController.java`, `SlaAnalyticsGraphQlController.java` and `FraudRiskGraphQlController.java`.

**Concern raised by sampled review:** membership/organization access may be checked without consistently enforcing operation-specific permissions for every sensitive query and mutation.

**Conflicting evidence:** ADR 0004 defines a role/permission model; recent VG-202 verification documents describe dual-context membership/revocation and related authorization tests. The current code may have changed or the initial sampled interpretation may be incomplete.

**Required work:** trace each controller → application service → authorization policy → repository. Build a role × operation × tenant matrix. Verify current role lookup, role downgrade, membership revocation, denial auditing and cross-tenant access. Reproduce any missing check with an actual HTTP/GraphQL integration test before changing code.

## R-010 — Operations collection query bounds may be incomplete or superseded

**Confidence:** SOURCE-LEAD / CONFLICTING  
**Severity:** Potentially high availability risk  
**Sampled paths:** Operations GraphQL controllers and JPA store/repository paths for operational tickets, notification outbox, SLA metrics, maintenance alerts and fraud-risk queue.

**Concern raised by sampled review:** some collection resolvers appeared to retrieve entire organization datasets or did not visibly enforce a maximum at the resolver boundary.

**Conflicting evidence:** the VG-205 residual acceptance inventory says list bounds, GraphQL workload limits, page limits and indexes landed. This concern may already be fixed.

**Required work:** verify schema arguments, resolver defaults/maxima, application service bounds, repository pagination, stable sort, tenant scope, indexes, query complexity/cardinality and integration tests. Close as superseded/disproven only with current source and test evidence.

## R-011 — Operational ticket reference generation may not be restart/multi-instance safe

**Confidence:** SOURCE-LEAD  
**Severity:** Potentially high data-integrity risk  
**Sampled path:** `services/operations-service/src/main/java/com/voltgrid/operations/application/ticket/OperationalTicketIntakeService.java`.

**Concern raised by sampled review:** a process-local `AtomicLong` reference sequence appeared to coexist with a database uniqueness constraint. A process restart or multiple service instances could reuse a reference.

**Required work:** inspect current implementation and migration. Write failing PostgreSQL tests for restart and two application contexts before changing code. Verify durable allocation, uniqueness and concurrent idempotency conflict recovery. If current implementation has already changed, record the evidence and mark the lead superseded.

## R-012 — BFF session store production topology requires an explicit decision

**Confidence:** SOURCE-LEAD + CONFIRMED-DOC  
**Severity:** High production-readiness risk  
**Sampled paths:** `apps/operator-web/src/lib/auth.ts`, `apps/operator-web/src/lib/auth-store.ts`; ADR 0002.

**Concern raised by sampled review:** the directory-backed session store uses filesystem persistence and process-local refresh locks; a memory fallback exists when a store directory is not configured. Sequential cross-process tests do not necessarily prove atomic save/logout/refresh races or multi-replica consistency.

**Existing evidence:** VG-202 documents claim a durable directory BFF store and logout/expiry/capacity tests. Other verification notes list managed Redis/PostgreSQL session service as remaining work.

**Required work:** decide the supported deployment topology. Test independent processes racing refresh, logout, save, expiry and capacity. Define token encryption at rest, session revocation consistency, restart recovery and production startup validation. Do not assume EFS or local filesystem is sufficient without proving locking/atomicity semantics.

## R-013 — Driver OIDC and API-client propagation needs route-by-route verification

**Confidence:** SOURCE-LEAD / CONFLICTING  
**Severity:** Potentially critical identity/tenant risk  
**Sampled paths:** `apps/driver-web/src/lib/**`, driver routes, and Station Service driver GraphQL controllers.

**Concern raised by sampled review:** some API clients appeared to use environment-provided authorization/organization headers while other paths used session-derived headers.

**Conflicting evidence:** PR #421 is merged and current code may contain additional driver OIDC work.

**Required work:** enumerate all driver routes and API clients; classify public vs private; prove private requests use the authenticated driver's current session and active tenant; test cross-driver/cross-tenant access and revoked sessions. Do not infer a vulnerability from environment-variable names alone.

## R-014 — No-op and local-capture adapters may be wired into runtime

**Confidence:** SOURCE-LEAD  
**Severity:** Feature-completeness and silent-loss risk  
**Sampled paths:** Operations complaint/ticket notification ports and Station offline-resilience reconciliation port; local capture notification adapter.

**Required work:** find every implementation and every Spring bean registration/profile/condition. Determine whether each is test-only, local-only, intentionally fail-closed or active in a deployment profile. For every production-required capability, implement a real adapter or explicit disabled state with visible operator/user messaging, retry, delivery status and alerting. Never silently report delivery/reconciliation success from a no-op adapter.

## R-015 — Production infrastructure is not currently deployed

**Confidence:** CONFIRMED-DOC  
**Severity:** Production-readiness blocker, not a current local-development bug  
**Evidence:** root README says AWS dev was intentionally retired and the previous ECR/ECS deployment jobs were removed. Terraform definitions remain under the dev environment. The README states no live VoltGrid AWS dev environment exists.

**Required work:** define the desired production topology and cost/security requirements. Separate dev/staging/prod. Add deployment, rollback, secrets, session store, frontend hosting, messaging, observability, backup and disaster recovery designs. Do not run Terraform apply or provision paid resources without approval.

## R-016 — Product scope and README positioning are inconsistent

**Confidence:** CONFIRMED-DOC  
**Severity:** Medium project communication risk  
**Evidence:** root README calls VoltGrid a learning-focused backend engineering project, while the feature catalogue and issue #64 define a broad 52-capability commercial CSMS/eMSP product with operator and driver applications.

**Required work:** agree the product positioning and update the root README only after the full architecture and feature status are reconciled. Avoid marketing claims beyond implemented and accepted behavior.

## R-017 — Historical audit findings may be stale

**Confidence:** CONFIRMED-DOC  
**Severity:** High audit accuracy risk  
**Evidence:** `docs/audit/05-security-findings.md`, `07-bug-register.md` and other VG-200 documents cite an older audit baseline (`e6bf891`, 2026-11-26). Later VG-202–208 verification dossiers record many fixes and residuals.

**Required work:** build a finding-by-finding reconciliation: still present, fixed with evidence, partially fixed, superseded, disproven or externally blocked. Never copy old Critical/High findings into a current report without checking current source.

## R-018 — External acceptance cannot be manufactured by software agents

**Confidence:** EXTERNAL-GATE  
**Severity:** Release blocker  
**Evidence:** VG-209 and human/external gate documents explicitly require owner attestation, counsel, independent penetration testing, representative load/recovery, hardware, provider and human UX evidence.

**Required work:** maintain a separate external gate register. Do not fabricate approvals, participant tests, penetration tests, load results, partner contracts, physical charger evidence or owner signatures.

## Risk disposition rule

Every risk must eventually be marked:

- FIXED — with source, test, commit and CI evidence.
- ALREADY_FIXED — with proof on current main.
- ACCEPTED_RISK — only through an authorized owner decision.
- SUPERSEDED — with the replacement and its evidence.
- DISPROVEN — with current source/test proof.
- BLOCKED_EXTERNAL — with named owner and required evidence.

No finding disappears by deleting a document or closing an issue.
