# 12 — Acceptance, evidence and release rules

## 1. Separate completion dimensions

Never use one generic “done” status.

Track each capability across:

1. **Specified:** requirements and acceptance criteria are understood.
2. **Implemented:** source code exists.
3. **Integrated:** UI/API/domain/persistence/provider path is connected.
4. **Tested:** required positive, negative and failure tests pass.
5. **Verified:** evidence is tied to an exact commit SHA and current CI run.
6. **Merged:** verified changes are present on main.
7. **Owner accepted:** owner reviewed and accepted the capability.
8. **Externally accepted:** counsel/provider/partner/hardware/security/human gate passed.
9. **Production deployed:** deployed to an approved environment and operationally verified.
10. **Commercially activated:** explicit owner approval and all external conditions met.

A merged UI foundation is not an integrated feature. A passing unit test is not a production acceptance test. A local simulator is not physical charger evidence.

## 2. Task status contract

Allowed task states:

- `NOT_STARTED`
- `READY`
- `IN_PROGRESS`
- `BLOCKED`
- `IMPLEMENTED`
- `TESTING`
- `VERIFIED`
- `PR_OPEN`
- `MERGED`
- `ACCEPTED`
- `ALREADY_VERIFIED`
- `SUPERSEDED`
- `DISPROVEN`

A task can be marked `ALREADY_VERIFIED` or `SUPERSEDED` without a new code change, but only with current evidence.

## 3. Minimum evidence per task

Record:

- Task ID.
- Parent GitHub issue.
- Feature ID or engineering milestone.
- Exact main/base SHA.
- Branch name.
- Changed files.
- Commit SHA.
- PR URL.
- Tests run.
- Exact commands.
- Pass/fail/skip counts.
- CI run URLs and job names.
- Database migration evidence, if applicable.
- Security/tenant/role evidence, if applicable.
- Failure/recovery evidence, if applicable.
- Remaining limitations.
- External gate and responsible owner.

Do not write “tests pass” without a command, result and SHA.

## 4. Required testing layers

### Unit tests

Use for domain invariants, pure business rules, mapping, formatting and deterministic calculations.

### Application/service tests

Use for orchestration, validation, transaction boundaries, idempotency and retry semantics.

### Infrastructure integration tests

Use real PostgreSQL, Flyway, Kafka, gRPC or other required infrastructure fixtures where the behavior depends on them. Testcontainers is already used in the repository; preserve and extend the existing patterns.

### HTTP/GraphQL/gRPC contract tests

Exercise real security filters, request mapping, error translation and serialization. A mocked controller method is not proof of an HTTP security boundary.

### Browser E2E

Exercise real user journeys, authentication, navigation, loading/error states, responsive layout, keyboard behavior and accessible semantics.

### Cross-service E2E

Exercise the actual frontend → API → service → database/event/provider path. State which external dependencies are simulated.

### Performance/recovery

Use representative data and workload. Record hardware/runtime assumptions, p50/p95/p99, throughput, failure rate, recovery time and limits. Never invent field performance.

## 5. Definition of done for a microtask

A microtask is complete only when:

- Its acceptance criteria are objective.
- The change is the smallest safe scope.
- Tests cover the intended behavior and relevant failure cases.
- Existing regression tests pass.
- The diff has been reviewed.
- No unrelated changes are included.
- Migrations are additive and verified.
- Documentation is updated where contracts or operations change.
- The commit is pushed and remote SHA verified.
- The PR has completed required checks.
- The owner has merged it where owner approval is required.
- The task ledger records evidence and limitations.

## 6. Definition of done for a feature

A feature is accepted only when:

- All original issue acceptance criteria are mapped.
- Backend/domain/persistence/API are complete where required.
- Authentication and authorization are enforced server-side.
- Tenant/resource scope is proven.
- Frontend journey is functional.
- Error, loading, empty, stale, disabled and recovery states are correct.
- Integrations are real or explicitly identified as sandbox/simulator.
- Tests cover normal, negative, concurrent and failure paths.
- Observability and runbooks exist where operationally relevant.
- Data migration/retention/privacy are addressed.
- External gates are either satisfied or clearly block activation.
- Exact evidence is tied to current main/release candidate SHA.

## 7. Pull request rules

- One cohesive microtask or small group of tightly related tasks per PR.
- No mega PR.
- No speculative refactor mixed with feature implementation.
- No PR while a conflicting PR edits the same boundary.
- No merge while required checks are pending, skipped unexpectedly or failing.
- No auto-merge without explicit owner approval.
- Do not use a successful rerun to hide an earlier failure; record both.
- If a test is flaky, fix the cause or quarantine with an explicit owner-approved rationale and expiry.

## 8. Release-candidate rule

A release candidate must have one exact SHA and immutable artifact digests.

All required backend, frontend, integration, security and infrastructure evidence must refer to that candidate. If main advances, either re-run affected verification or produce a new candidate.

## 9. Release status must remain honest

Report separately:

- Software implementation status.
- Automated test status.
- Security status.
- Deployment architecture status.
- Environment deployment status.
- External approval status.
- Commercial activation status.

Do not claim production readiness while any mandatory external or operational gate is open.
