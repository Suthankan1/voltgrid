# 01 — Repository baseline

## 1. Exact snapshot

| Item | Observed value |
|---|---|
| Repository | `Suthankan1/voltgrid` |
| Default branch | `main` |
| Main SHA | `d38504df3e05752bfadb2768178c52ad897d833e` |
| Main subject | `feat(mic-01): operator micromobility UI (fail-closed) (#462)` |
| Commit timestamp | `2026-12-02T11:53:30Z` |
| Repository visibility | Public |
| GitHub connector permissions | Admin / maintain / push / pull available |
| Git tree entries | 3,190 |
| Tracked files in tree | 2,690 |
| Main branch protected | No (`protected: false`) |
| Repository rulesets | Empty array |
| Currently open PRs | 0 |
| Open issue records | 44 |
| Remote branches | 259 across three branch-list pages |
| PR records inspected | 200 most recently updated records |
| Merged in those 200 | 179 |
| Closed without merge in those 200 | 21 |

These are point-in-time GitHub API observations. The audit agent must refresh them at the start of the local audit and record its own exact SHA.

## 2. Repository shape

Top-level directories include:

- `.github/`
- `apps/`
- `contracts/`
- `docs/`
- `infrastructure/`
- `integration-tests/`
- `observability/`
- `services/`
- `tests/`

The previous inventory counted approximately:

- 1,266 Java files.
- 403 TypeScript/TSX files.
- 591 Markdown files.

These counts should be regenerated from `git ls-files`, not treated as immutable.

## 3. Main runtime components

### Backend

- `services/authorization-service`
- `services/station-service`
- `services/operations-service`

The repository uses Java/Spring Boot, PostgreSQL/Flyway, GraphQL, gRPC/Protobuf, OCPP 2.0.1, WebSockets, Kafka and Testcontainers.

The service boundaries and actual runtime bean wiring must be reconstructed from source. Do not infer architecture solely from directory names or README diagrams.

### Frontend

- `apps/operator-web`
- `apps/driver-web`

Both applications require complete route, component, API-client, authentication, responsive and browser-test inventories.

### Contracts and infrastructure

- `contracts/` contains shared contracts.
- `infrastructure/terraform/` contains Terraform.
- `integration-tests/` contains local integration environments.
- `observability/` contains observability configuration.
- `tests/` contains cross-cutting tests and infrastructure checks.

## 4. Existing product planning

The feature catalogue lists 52 stable product capabilities across six phases:

- Phase A — commercial security foundation.
- Phase B — production charging management.
- Phase C — driver and billing pilot.
- Phase D — commercial expansion.
- Phase E — differentiation.
- Phase F — advanced capabilities.

The engineering roadmap lists nine milestones:

- VG-201 — correctness and critical bug hardening.
- VG-202 — identity and access management.
- VG-203 — transport encryption and network boundaries.
- VG-204 — distributed reliability and outbox recovery.
- VG-205 — bounded data access and database lifecycle.
- VG-206 — DevSecOps and supply-chain security.
- VG-207 — observability, SRE and recovery readiness.
- VG-208 — OCPP 2.0.1 charging operations and metering.
- VG-209 — release verification and external acceptance.

The task backlog in this package decomposes these existing epics; it does not replace their original acceptance criteria.

## 5. AWS and deployment posture

The root README states that the prior AWS development environment in `ap-southeast-1` was intentionally retired to avoid ongoing cost. It describes Terraform definitions remaining in `infrastructure/terraform/environments/dev`, but no live VoltGrid AWS dev environment.

This is not a defect by itself. It means the next audit must distinguish:

1. Locally runnable application.
2. Reproducible development infrastructure.
3. Production deployment architecture.
4. A provisioned production environment.
5. A commercially activated service.

The prior README explicitly says the former ECR/ECS deployment jobs were removed after retirement of the AWS environment. Do not assume an active production deployment pipeline exists.

## 6. Current workflow observation

On the baseline SHA, the latest three push workflows observed were:

| Workflow | Run | Result |
|---|---:|---|
| CodeQL Analysis | 46875667270 | Success |
| Operator Web CI | 46875667178 | Success |
| Security Scanning | 46875667120 | Success |

These three green runs do not constitute a full backend + driver + operator + infrastructure release gate. Determine which workflows are path-filtered and which modules were actually tested on this commit.

## 7. Existing documents that must be reconciled

- `README.md`
- `docs/audit/01-executive-summary.md` through `17-release-readiness.md`
- `docs/audit/findings.csv`
- `docs/audit/verification/**`
- `docs/development/autonomous-execution/**`
- `docs/product/feature-catalogue.md`
- `docs/product/delivery-roadmap.md`
- `docs/product/architecture-and-release-gates.md`
- `docs/product/commercial-readiness.md`
- `docs/adr/**`
- `docs/security/**`
- `docs/redesign/**`
- `docs/releases/**`

Do not delete or overwrite historical evidence. Mark historical snapshots as historical and add a current-head reconciliation.
