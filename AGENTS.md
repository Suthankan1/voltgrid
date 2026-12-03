# AGENTS.md — VoltGrid contributor and coding-agent instructions

Applies to the entire repository. Read applicable nested AGENTS.md files before editing; the [Operator Web instructions](apps/operator-web/AGENTS.md) contain framework-specific guidance and must be preserved. More specific guidance supplements these rules; it must not weaken security or owner approval boundaries.

## 1. Start from the live repository

- Read [README.md](README.md), [SECURITY.md](SECURITY.md), the applicable ADRs in [docs/adr](docs/adr/README.md), and the original GitHub issue.
- Read the [canonical tracker guide](docs/development/completion/README.md), [checkpoint](docs/development/completion/CHECKPOINT.md), [task ledger](docs/development/completion/TASKS.csv), [issue mapping](docs/development/completion/GITHUB-ISSUES.csv), [blockers](docs/development/completion/BLOCKERS.md), [evidence](docs/development/completion/EVIDENCE.md) and [required-check plan](docs/development/completion/REQUIRED-CHECKS.md). Check the actual remote issue, PR, branch and CI state; historical documents may lag main.
- Inspect local changes before modifying files. Preserve unrelated user work, untracked files and existing tests. Never reset, clean or stash someone else's changes without permission.
- Work on one assigned, dependency-ready task at a time with one accountable implementation agent and at most one active delivery PR. Reconcile previously merged or verified work before writing replacement code. Do not launch a new batch without an assignment.

From the repository root, use the following preflight where Git access is available:

```sh
git status --short
git fetch origin --prune
git rev-parse origin/main
python3 docs/development/completion/validate_tracker.py
```

The validator checks tracker consistency, not the truth of test, CI or external acceptance evidence.

## 2. Architecture and ownership

| Area | Responsibility |
| --- | --- |
| `services/station-service/` | Station connectivity and OCPP 2.0.1, transactions, meters, station commands and authoritative station state |
| `services/authorization-service/` | Charging-token authorization and credential lifecycle |
| `services/operations-service/` | Operational projections, bounded queries and Operations GraphQL |
| `contracts/` | Shared protocol contracts; preserve compatibility across producers and consumers |
| `apps/driver-web/`, `apps/operator-web/`, `apps/shared-auth/` | Separate web experiences and server-side authentication/session boundaries |
| `infrastructure/`, `observability/`, `integration-tests/`, `tests/` | Reproducible infrastructure, instrumentation and verification |

Keep service-owned PostgreSQL boundaries. Use existing gRPC, GraphQL, OCPP and Kafka contracts rather than bypassing service APIs or directly writing another service's database. Preserve transactional outbox publication, durable consumer idempotency, deterministic ordering, bounded retries and database-backed concurrency guarantees. Prefer existing module conventions and small, comprehensible changes over new abstractions or services.

Backend code uses the Java 25 / Spring Boot Maven projects. Frontends use Next.js, React, TypeScript and pnpm. Read actual POMs, lockfiles, package scripts, workflow definitions and framework documentation before selecting commands or APIs. Do not assume every service or app has the same scripts.

## 3. Non-negotiable security invariants

- Authenticate at the correct trust boundary; validate issuer, audience, signature, expiry and applicable device credentials. Derive actor and tenant from verified identity and current membership; never trust a browser-supplied tenant or role as authority.
- Authorize each sensitive operation and resource, including GraphQL resolvers and gRPC/HTTP entry points. Test negative, cross-tenant and revoked-membership cases. Bound pagination, query complexity and input sizes.
- Keep OIDC tokens and session encryption keys server-side. Preserve opaque browser cookies, callback replay protection, current membership, refresh serialization and logout fencing. Follow [ADR 0018](docs/adr/0018-multi-replica-browser-sessions.md) for PostgreSQL grants, encrypted envelopes, separate app database roles and fail-closed startup. A late refresh must not restore revoked access.
- Preserve credential hashing/fingerprinting, rotation and revocation; never log raw token material, authorization headers, opaque handles, passwords or personal data.
- Keep production TLS, least-privilege database identities and migration/runtime separation intact. Never broaden permissions or disable security to make tests pass. Explicit test-only settings belong only in isolated fixtures.
- Preserve OCPP connection-generation ownership, command dispatch fencing, bounded sequence processing, transaction idempotency and event ordering. Do not make a stale connection authoritative.
- Preserve financial integrity, auditable state transitions and explicit activation checks. Use fake providers and simulators for local tests; do not turn them into production successes.
- Apply least-privilege CI permissions, verify external Action pins against upstream commits, and keep untrusted PR code away from privileged credentials, deployment, signing and cross-run artifacts.
- Use the [security policy](SECURITY.md) for suspected vulnerabilities; do not publish exploit details or sensitive evidence.

## 4. Implementation and tests

Inspect existing behavior and reproduce the gap before changing production code. Credit historical tests and PRs only after checking that their evidence applies to the current tree. Preserve public APIs, protobuf field identities, event compatibility and migration history; add forward migrations rather than editing applied ones.

Add focused regression tests for the affected boundary. Include invalid inputs, concurrency, timeout, retry, replay, revocation and failure cases as applicable. Use real PostgreSQL/Kafka Testcontainers, independent process fixtures and actual protocol/browser paths where the acceptance criteria demand them. Mocks alone do not prove database, network or multi-instance behavior.

Common commands (inspect the relevant README and workflows for exact environment prerequisites and CI profiles):

| Scope | Commands |
| --- | --- |
| Backend service | From the affected Maven project, `./mvnw test`; use the existing integration profiles and commands from its CI workflow for real integration verification |
| Driver Web | From `apps/driver-web`: `pnpm install --frozen-lockfile`, `pnpm test`, `pnpm lint`, `pnpm typecheck`, `pnpm build`, `pnpm test:e2e` |
| Operator Web | From `apps/operator-web`: `pnpm install --frozen-lockfile`, `pnpm test`, `pnpm lint`, `pnpm build`, `pnpm test:e2e`, `pnpm test:e2e:cross-browser`, `pnpm test:a11y`; use `pnpm test:e2e:live` with the documented live fixture |
| Shared auth | Follow ADR 0018; from the root, `python3 integration-tests/browser-sessions/test-postgres-store.py -v` and `node --test integration-tests/browser-sessions/test-postgres-runtime.mjs` with their isolated prerequisites |
| Workflow changes | Validate YAML and run applicable `actionlint` and repository infrastructure fixtures under `tests/infrastructure/` |
| Terraform | Use formatting, validation and authorized plan-only checks for the affected environment; no apply |
| Every delivery | `git diff --check`, review staged changes and run the canonical tracker validator |

Use the pinned tool versions and frozen dependencies. Do not weaken assertions, use forced browser clicks, arbitrarily extend timeouts, skip tests silently or mask a failed command. Keep retries bounded and limited to classified transient failures. Preserve accessibility, responsive layout, navigation and actual user workflow behavior.

The release-candidate workflow is the authoritative aggregate for applicable full-repository verification. Read the actual current scope rules: do not assume root Markdown files qualify for the docs-only path. A cancelled, missing or unexpectedly skipped required job is not a pass.

## 5. Git and PR delivery

- Use a scoped branch created from refreshed main. Validate prospective names with `python3 .github/scripts/validate-branch-name.py "$branch"`. Use clear names such as `feat/...`, `fix/...`, `ci/...` or `docs/...`; substitute real names, never literal placeholders.
- Never delete main, push directly to main, force-push, rewrite shared history, delete tags or perform broad branch cleanup. Preserve active and uncertain branches; remove a redundant temporary branch only with authorization and verified ancestry.
- Use [the PR template](.github/pull_request_template.md). Include stable task ID, individual issue, parent, scope, exact changes, acceptance criteria, test commands/counts, tested SHA, security and compatibility impact, rollback and remaining limitations.
- Use `Refs #...` for partial work. Use closing references only when full task acceptance is genuinely demonstrated. Do not automatically close parent milestones or master issue #64.
- Push only the scoped branch. Verify required native checks, release results, candidate tree and review state. Do not enable auto-merge, merge a PR or approve your own work without the applicable owner process and authorization. Never bypass protection or downgrade the agreed independent-review policy because repository settings are weaker.
- Check [the owner governance issue #527](https://github.com/Suthankan1/voltgrid/issues/527) and the [required-check plan](docs/development/completion/REQUIRED-CHECKS.md). Do not edit repository rulesets, permissions or environments without explicit approval.
- Stop at an unsatisfied delivery gate. Record a durable checkpoint and do not open competing implementation or tracker PRs.

## 6. Evidence and canonical tracking

Update the existing completion tracker when doing assigned task work. Preserve stable task IDs, original criteria, parent relationships and GitHub mappings; never generate a duplicate issue set or competing roadmap. Refine dependencies from source, not issue-number adjacency.

Record actual test commands and pass/fail/skip counts, environment, verified SHA, CI run and attempt, implementation PR, actual merge SHA, limitations and owner actions. Verify the tested candidate tree against merged main. Do not manufacture future hashes, fake CI output, independent approval, production proof or human acceptance.

Keep security-sensitive details out of public evidence. Sanitize logs and artifacts and use bounded retention; never publish authentication material, production state or real customer data. A tracker label is not a substitute for proof.

For interrupted work, record the active task, branch, PR, tested SHA, changed paths, evidence, blocker and exact safe next action. Respect the assigned batch stop condition.

## 7. Owner and external gates

Read the [live blockers](docs/development/completion/BLOCKERS.md) and [human/external gate register](docs/programme/recovery-2026-12-02/13-human-and-external-gates.md) before production-sensitive work. Keep gates fail-closed until the required owner/provider evidence exists.

In particular:

- No paid cloud provisioning, Terraform apply, production rollout or destructive restore without explicit owner authorization.
- #520 tracks production shared BFF topology and restore acceptance separately from merged runtime code. Test restores in isolated namespaces and invalidate historical sessions before traffic.
- #535 tracks authorized hosted fork-isolation evidence separately from static checks and same-repository CI.
- No real payment capture, physical charger commands, roaming settlement, utility dispatch, destructive purge or commercial activation without the relevant human/provider approvals.
- Do not fabricate legal review, penetration-test evidence, capacity measurements, accessibility/user acceptance, partner agreements or signed release attestation.

Local and isolated software verification may continue where independent of blocked external acceptance. Do not represent that work as permission to deploy or as a production-readiness claim.
