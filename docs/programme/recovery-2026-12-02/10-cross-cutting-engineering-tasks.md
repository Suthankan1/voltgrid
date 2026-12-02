# 10 — Cross-cutting engineering microtasks

These tasks apply across the repository rather than to one product epic. Execute them only after the full source audit confirms the current gap. Preserve existing working patterns unless evidence justifies change.

## Repository, Git and documentation

| Task ID | Microtask | Required work | Acceptance evidence |
|---|---|---|---|
| X-REPO-001 | Generate tracked-file manifest | Run `git ls-files`; record path, type, module, blob SHA, size, purpose and review state for every tracked file. | No tracked file silently omitted; manifest SHA matches audited main. |
| X-REPO-002 | Classify generated and vendored files | Identify generated sources, lockfiles, build outputs, binary assets, fixtures and vendored code. | Each category has an explicit review method and no generated artifacts mistaken for source. |
| X-REPO-003 | Build module ownership map | Assign every source/config/test file to its service, app, contract or infrastructure owner. | Every file has a responsible module and dependency map. |
| X-REPO-004 | Search unfinished markers | Search TODO/FIXME/XXX/UnsupportedOperationException/NotImplemented/placeholder/no-op paths. | Every result is classified as active gap, test fixture, intentional disabled behavior or obsolete. |
| X-GIT-001 | Reconcile all remote branches | Compare every branch with main and associated PR. | Branch ledger classifies all refs; unique work is preserved. |
| X-GIT-002 | Reconcile all PRs | Inspect metadata, patches, commits, comments, reviews and checks. | PR ledger records merged/superseded/unique/abandoned status. |
| X-GIT-003 | Investigate force-push history | Use PR timeline, reflogs and authorized audit logs. | Confirmed events include old/new SHA and impact; unavailable evidence is marked unknown. |
| X-GIT-004 | Correct branch-name validation | Identify branch automation and reject unresolved template placeholders. | Automated tests reject `{branch}`, whitespace and invalid refs. |
| X-GIT-005 | Define single-agent branch protocol | Write exact branch, commit, push, PR and merge rules. | One active task, no force-push and no direct main push. |
| X-DOC-001 | Reconcile root README | Align project description with actual product scope and current capabilities. | No stale, contradictory or unsupported completion claims. |
| X-DOC-002 | Reconcile ADRs | Compare each ADR with actual source/config and later decisions. | Accepted/superseded/proposed decisions are distinguished. |
| X-DOC-003 | Reconcile old audit findings | Map historical findings to current code and evidence. | Every old finding has a current disposition. |
| X-DOC-004 | Rebuild execution checkpoint | Replace stale main SHA/PR list with verified current state after audit. | Checkpoint matches current main and contains exact next task. |

## Backend and data quality

| Task ID | Microtask | Required work | Acceptance evidence |
|---|---|---|---|
| X-BE-001 | Inventory production bean wiring | Map all Spring beans, profiles, conditions and adapter implementations. | No unexplained duplicate or no-op production bean. |
| X-BE-002 | Inventory API contracts | Extract GraphQL schema, REST routes, gRPC/proto and external contracts. | Every operation maps to controller, service, authorization and tests. |
| X-BE-003 | Inventory exception mapping | Review error translation and public error contracts. | No stack traces/secrets exposed; domain errors map consistently. |
| X-BE-004 | Inventory time semantics | Review timezone, UTC, event time, processed time, clock skew and effective dates. | Time behavior has explicit contract and deterministic tests. |
| X-BE-005 | Inventory numeric/financial types | Review money, energy, power, meter precision and rounding. | No floating-point money; units and conversions are tested. |
| X-BE-006 | Verify transaction boundaries | Trace each write and outbox/event boundary. | Failure tests prove atomicity or documented compensation. |
| X-BE-007 | Verify concurrency controls | Inspect optimistic/pessimistic locks, unique constraints, leases and idempotency. | Race tests cover every shared state transition. |
| X-BE-008 | Verify tenant scope at repository level | Review query predicates and write ownership, not only controller guards. | Cross-tenant integration tests fail closed. |
| X-BE-009 | Verify pagination everywhere | Find every collection and enforce max, stable sort and cursor semantics. | No unbounded collection endpoint remains without explicit justification. |
| X-BE-010 | Verify secrets and redaction | Inspect logs, exception payloads, traces and test output. | No credentials, tokens or prohibited PII leak. |

## Frontend and user experience

| Task ID | Microtask | Required work | Acceptance evidence |
|---|---|---|---|
| X-FE-001 | Inventory all operator routes | Record route, role, data source, mutations, empty/error/loading states and tests. | Route matrix is complete. |
| X-FE-002 | Inventory all driver routes | Record route, public/private status, session requirement, tenant scope and API client. | Route matrix is complete and cross-driver tests exist. |
| X-FE-003 | Inventory every API client | Trace auth headers, tenant headers, retry and error handling. | No static service token substitutes for a user's identity. |
| X-FE-004 | Verify session expiry UX | Test expired/revoked session and safe return to login. | No private page or mutation continues with stale session. |
| X-FE-005 | Verify responsive navigation | Reproduce all viewport sizes and scroll/overflow behavior. | No navigation item is inaccessible outside viewport. |
| X-FE-006 | Verify accessibility | Keyboard, focus, labels, semantics, contrast and screen reader behavior. | Automated plus manual evidence is recorded. |
| X-FE-007 | Verify localization infrastructure | Missing keys, locale fallback, dates, currencies and long strings. | All critical journeys are ready for reviewed translations. |
| X-FE-008 | Verify loading/empty/error states | Review every data-driven page. | No indefinite spinner, fake data or silent empty failure. |
| X-FE-009 | Verify no-op/disabled UX | Ensure disabled capabilities explain why and what is required. | User is never shown a fake successful operation. |
| X-FE-010 | Add end-to-end journey map | Link each product feature to browser journey and backend evidence. | Every pilot journey has a complete test plan. |

## CI, security and supply chain

| Task ID | Microtask | Required work | Acceptance evidence |
|---|---|---|---|
| X-CI-001 | Inventory all workflow triggers | Review paths, branches, permissions, secrets and job dependencies. | Workflow inventory includes every YAML file. |
| X-CI-002 | Fix main cancellation semantics | Separate PR supersession from main/release verification. | Main checks complete for immutable SHA. |
| X-CI-003 | Add backend aggregate verification | Build all three services and integration suites on release candidate. | Exact SHA has complete backend evidence. |
| X-CI-004 | Add driver web quality gates | Frozen install, test, lint, tsc, build, E2E and accessibility. | Driver pipeline reports all required jobs. |
| X-CI-005 | Add operator browser regression coverage | Fix viewport failures and run cross-browser. | All required browsers and viewports pass. |
| X-CI-006 | Add full release-candidate verification | Run relevant modules even when PR path filters skip them. | Release evidence lists pass/fail/skipped explicitly. |
| X-CI-007 | Improve Maven dependency resilience | Cache, bounded retries/backoff and concurrency tuning. | Transient 429 is handled without masking real failures. |
| X-CI-008 | Review workflow permissions | Minimize GITHUB_TOKEN permissions and protect privileged environments. | Static policy checks and fork tests pass. |
| X-CI-009 | Pin and update Actions | Use reviewed immutable action SHAs and controlled update cadence. | No unpinned third-party action remains. |
| X-SEC-001 | Run Gitleaks and history scan | Scan working tree and history where authorized. | Findings are remediated/rotated or formally dispositioned. |
| X-SEC-002 | Generate SBOMs | Produce SBOM per releasable service/frontend artifact. | SBOM is linked to image digest and commit SHA. |
| X-SEC-003 | Scan containers and IaC | Run Trivy or approved scanners against images and Terraform. | Critical/High findings are resolved or approved. |
| X-SEC-004 | Verify release provenance | Record source SHA, builder, dependencies, artifact digest and signature. | Artifact provenance can be independently checked. |

## Infrastructure and operations

| Task ID | Microtask | Required work | Acceptance evidence |
|---|---|---|---|
| X-INFRA-001 | Inventory Terraform resources | Map resources, IAM, networks, secrets, DB, ECS, ALB and DNS. | Current topology diagram matches code. |
| X-INFRA-002 | Separate environment configuration | Design dev/staging/prod without copying dev defaults blindly. | Environment-specific variables and safety validation exist. |
| X-INFRA-003 | Design frontend hosting | Decide hosting/CDN/origin, TLS, cache and invalidation. | Reproducible frontend deployment plan exists. |
| X-INFRA-004 | Design shared session storage | Select Redis/PostgreSQL/other after consistency and cost review. | Multi-replica refresh/logout semantics are proven. |
| X-INFRA-005 | Design production messaging | Evaluate Kafka/MSK/managed alternatives and operational ownership. | Broker choice has cost, failure, security and restore plan. |
| X-INFRA-006 | Design secrets/KMS lifecycle | Define secret injection, rotation, access and emergency rotation. | No production default secret or committed secret. |
| X-INFRA-007 | Design database HA/backup | Define backup retention, PITR, encryption, restore and deletion protection. | Restore drill meets owner-approved RPO/RTO. |
| X-INFRA-008 | Design deployment/rollback | Define immutable image, health gates, migration ordering and rollback. | Staging deployment/rollback evidence exists before prod. |
| X-INFRA-009 | Define autoscaling and capacity | Derive limits from representative load and service behavior. | Capacity model and load evidence are documented. |
| X-INFRA-010 | Define operational paging | Assign owners, alerts, rota, escalation and incident workflow. | Human-approved paging plan and runbooks exist. |

## Release and programme quality

| Task ID | Microtask | Required work | Acceptance evidence |
|---|---|---|---|
| X-REL-001 | Define software-complete vs production-ready | Use separate status dimensions. | No ambiguous single completion badge. |
| X-REL-002 | Define release candidate freeze | Freeze exact SHA and immutable artifact digests. | All evidence references the same candidate. |
| X-REL-003 | Verify migration upgrade/rollback | Test supported upgrade paths and recovery. | No destructive or rewritten migration. |
| X-REL-004 | Verify backup restore and replay | Restore database and event data in isolated environment. | Counts, checksums and business state reconcile. |
| X-REL-005 | Complete risk disposition | Resolve or formally accept every Critical/High risk. | Signed/approved disposition with expiry if applicable. |
| X-REL-006 | Reconcile every feature criterion | Compare issue, catalogue, code, test and evidence. | All 52 capabilities have honest status. |
| X-REL-007 | Complete owner acceptance | Review UX, security, product and release evidence. | Explicit owner decision on release candidate SHA. |
| X-REL-008 | Publish final engineering handbook | Document architecture, local setup, deployment, operations and recovery. | A new maintainer can reproduce and operate the supported environment. |
