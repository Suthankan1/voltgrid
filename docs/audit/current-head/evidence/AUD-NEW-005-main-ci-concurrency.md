# AUD-NEW-005 — Main CI concurrency (evidence)

**Task:** AUD-NEW-005  
**Finding:** F-CI-003  
**Base SHA:** `3457f0dcba88d89e68f141588e8674dab63285a6` (merged audit package)  
**Branch:** `fix/aud-new-005-main-ci-concurrency`

## Change

Updated concurrency groups in nine workflows from `github.ref` (with `cancel-in-progress: true`) to:

```yaml
group: <workflow>-${{ github.event.pull_request.number || github.sha }}
cancel-in-progress: true
```

### Workflows

- `.github/workflows/operator-web-ci.yml`
- `.github/workflows/driver-web-ci.yml`
- `.github/workflows/codeql.yml`
- `.github/workflows/security-scan.yml`
- `.github/workflows/station-service-ci.yml`
- `.github/workflows/authorization-service-ci.yml`
- `.github/workflows/authorization-flow-e2e.yml`
- `.github/workflows/operations-service.yml`
- `.github/workflows/local-observability-ci.yml`

`terraform-ci.yml` had no concurrency block; left unchanged.

## Acceptance

| Criterion | Result |
|---|---|
| PR runs for the same PR still share a group and may cancel superseded heads | Yes (keyed by PR number) |
| Main/push/schedule runs keyed by immutable `github.sha` | Yes |
| A later main push cannot cancel an in-flight run for an earlier SHA | Yes (distinct groups) |
| Cancelled ≠ passed remains documented | Unchanged policy; cancellation of a different SHA no longer occurs for main |

## Residual

- **AUD-NEW-007:** owner must still enable branch protection/rulesets (admin).
- Path-filtered workflows and missing release-candidate aggregate remain separate tasks.
