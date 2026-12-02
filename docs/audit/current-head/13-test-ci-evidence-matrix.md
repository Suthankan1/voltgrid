# 13 — Test / CI evidence matrix

**Audited SHA:** `e1fbe99c9da9a0f6aa38d3e9e7ecfffcd883271e`

| Suite | Triggered on audited SHA? | Last known result | Evidence quality |
|---|---|---|---|
| Security Scanning | Yes | success 46890424118 | Partial (not full product) |
| CodeQL | Yes | success 46890424342 | Language extraction only |
| Operator Web unit/lint/tsc/build/e2e/a11y | No (docs paths) | success on `` parent era tip d38504df run 46875667178; prior PR heads failed viewport | Incomplete for audited SHA |
| Driver Web `pnpm test` | No | unknown on audited SHA | Insufficient gate even when green |
| Station/Operations/Authorization CI | No | not on docs commit | Must run on RC SHA |
| Terraform CI | No | — | plan-only only; no apply |
| Full release-candidate aggregate | **Missing** | — | Required before VG-209 software claim |

## Commands to run on next RC SHA (not executed as acceptance in this audit)

```bash
# per service
./mvnw -f services/station-service/pom.xml test
./mvnw -f services/operations-service/pom.xml test
./mvnw -f services/authorization-service/pom.xml test
# frontends
cd apps/operator-web && pnpm install --frozen-lockfile && pnpm test && pnpm lint && pnpm exec tsc --noEmit && pnpm build && pnpm test:e2e
cd apps/driver-web && pnpm install --frozen-lockfile && pnpm test && pnpm build
# terraform
terraform -chdir=infrastructure/terraform fmt -check && terraform -chdir=infrastructure/terraform validate
```

Record SHA, command, exit code, and skipped jobs. Skipped ≠ passed.
