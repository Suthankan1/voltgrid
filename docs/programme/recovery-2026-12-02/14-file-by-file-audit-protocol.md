# 14 — Exhaustive file-by-file audit protocol

## 1. Purpose

The previous repository snapshot contained 2,690 tracked files. A trustworthy takeover requires a file-level inventory and evidence-backed disposition. Reading README files and selected controllers is not a complete source audit.

The audit agent must use a full local checkout and inspect the actual source at the refreshed main SHA.

## 2. Establish a safe baseline

Before reading or changing files:

```bash
git status --short --branch
git remote -v
git fetch --all --prune
git switch main
git pull --ff-only origin main
git rev-parse HEAD
git log -1 --decorate --date=iso-strict --format=fuller
git branch -avv
git tag --list
```

If the working tree is not clean, stop and preserve the state. Do not stash, reset, clean or overwrite user changes without understanding them.

Record:

- Full current SHA.
- Parent SHA.
- Commit subject/time/author.
- Local/remote refs.
- Working-tree state.
- Tool versions.
- OS/runtime.
- Whether history is shallow.

If the checkout is shallow, fetch complete history before Git archaeology.

## 3. Generate the file manifest

Use:

```bash
git ls-files -z
```

Create one manifest row for every tracked file. Recommended columns:

- Path.
- Git blob SHA.
- File size.
- Extension/language.
- Module/owner.
- Source/config/test/docs/generated/binary classification.
- Purpose.
- Primary dependencies/callers.
- Tests that exercise it.
- Review status.
- Findings.
- Required action.
- Reviewer note.

Do not silently omit dotfiles, hidden workflow files, SQL migrations, scripts, lockfiles, protobuf contracts, Terraform, Dockerfiles or test fixtures.

## 4. File reading policy

### Must read fully

- Production source.
- Test source.
- GraphQL schemas.
- Protobuf and API contracts.
- Flyway migrations.
- Application properties and YAML.
- Spring security and bean configuration.
- Dockerfiles and Compose.
- Terraform.
- GitHub Actions workflows.
- Deployment scripts.
- ADRs and current product acceptance documents.
- Operational runbooks.

### Specialized review

- Lockfiles: inspect dependency graph, scripts, integrity and package-manager version.
- Generated source: identify generator and source contract; inspect representative generated output where needed.
- Binary/media assets: record type, provenance, size, license and usage.
- Large fixtures: inspect format, data classification and representative content.
- Vendored code: identify upstream/version/license and patch status.

A specialized review is not an excuse to omit a file from the manifest.

## 5. Read in dependency order

1. Repository root and build system.
2. Contracts and shared libraries.
3. Application entry points and configuration.
4. Security filters, JWT validators and identity context.
5. Domain models and state machines.
6. Application/use-case services.
7. Persistence repositories and entity mappings.
8. Flyway migrations.
9. Messaging producers/consumers/outbox/inbox.
10. GraphQL/HTTP/gRPC/OCPP controllers and adapters.
11. Frontend auth/session/API clients.
12. Frontend routes/components/state.
13. Tests by layer.
14. Docker/Compose/Terraform.
15. Workflows and observability.
16. ADRs, product specs and audit dossiers.

## 6. Build call and data-flow graphs

For each important use case, identify:

- Entry point.
- Authentication principal.
- Tenant/organization context.
- Permission check.
- Request validation.
- Application service.
- Domain aggregate.
- Transaction boundary.
- Repository.
- Database table/migration.
- Outbox/event.
- Consumer/projection.
- External provider.
- Response/UI state.
- Audit and observability.

Use source search and IDE/compiler navigation to confirm actual callers. Do not rely on class names or comments.

## 7. Required searches

At minimum search for:

- `TODO`, `FIXME`, `XXX`, `HACK`.
- `UnsupportedOperationException`, `NotImplementedException`.
- `throw new Error("not implemented")`.
- Placeholder/mock/demo/sample responses.
- In-memory repositories and stores.
- No-op/null/local-capture adapters.
- Static authorization headers.
- Default/fallback secrets.
- `permitAll`, anonymous routes and unprotected GraphQL fields.
- Unbounded `findAll` and collection returns.
- Missing page maxima.
- Dynamic SQL or raw query construction.
- `@Transactional` boundaries.
- `@Version` and locking.
- Retry loops and recursive callbacks.
- Broad exception catches.
- Ignored return values and empty catches.
- TODO migrations and disabled feature flags.
- `@Profile` and `@ConditionalOnProperty`.
- Sensitive logging and exception payloads.
- Hard-coded URLs, ports, credentials and tenant IDs.

Every match must be classified. A test-only in-memory fixture is not a production defect.

## 8. Database and migration review

For every service:

- List all migrations in order.
- Read each SQL file.
- Extract tables, columns, constraints, indexes, triggers and data updates.
- Identify applied migration assumptions.
- Compare JPA mappings to schema.
- Find repository queries and sort/page requirements.
- Identify uniqueness and concurrency assumptions.
- Identify retention and PII fields.
- Verify migration history is never rewritten.

Run migration tests only in disposable databases. Never run destructive scripts against a real environment.

## 9. Test quality review

For every test class record:

- Behavior tested.
- Layer.
- Mocked dependencies.
- Real dependencies.
- Whether Spring security is active.
- Whether the real HTTP/GraphQL/gRPC/WebSocket path is used.
- Whether tenant and role are signed/authoritative.
- Whether the test could pass with incorrect production behavior.
- Whether failure/recovery/concurrency is covered.

A mocked service test cannot prove an HTTP authorization filter. A direct method call cannot prove network transport. A Testcontainers test cannot prove cloud IAM configuration.

## 10. Run commands only after the audit plan

The agent must first inspect actual scripts and POMs. Then run:

- Maven wrapper commands per service.
- Relevant focused unit tests.
- Testcontainers integration tests.
- Full service tests.
- Frontend frozen installs.
- Frontend tests/lint/typecheck/build.
- Playwright browser suites.
- Accessibility checks.
- Compose integration.
- Terraform fmt/validate/plan-only.
- Gitleaks/CodeQL/SCA/Trivy.

Do not run Terraform apply, production deployment, live payments or hardware commands.

Record every command and result. If an environment dependency is unavailable, record the exact blocker and do not claim success.

## 11. File review status

Every tracked file must end in one of:

- `FULLY_REVIEWED`
- `SPECIALIZED_REVIEWED`
- `GENERATED_SOURCE_TRACED`
- `BINARY_ASSET_RECORDED`
- `HISTORICAL_DOC_RECONCILED`
- `NOT_RELEVANT_WITH_REASON`
- `BLOCKED_WITH_REASON`

There must be no unexplained `NOT_REVIEWED` files at audit completion.

## 12. Audit completion test

The audit is incomplete if:

- Any production source file is unaccounted for.
- Any migration is unreviewed.
- Any workflow is unreviewed.
- Any frontend API client lacks a route/authentication classification.
- Any product capability lacks an end-to-end acceptance map.
- Any Critical/High finding lacks evidence or explicit uncertainty.
- The task backlog lacks dependencies or objective acceptance criteria.
- The main SHA in the audit differs from the audited checkout.
