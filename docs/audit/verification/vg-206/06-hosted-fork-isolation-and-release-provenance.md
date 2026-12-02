# VG-206 hosted fork-isolation + release provenance inventory

Dated 2026-12-02 (Asia/Colombo). Programme tracking Refs [#8](https://github.com/Suthankan1/voltgrid/issues/8) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only — do **not** reopen #8 or claim commercial / production closure.

Closes the **Mac/CI-YAML** portion of the OPEN cell in [05-finding-disposition-register.md](05-finding-disposition-register.md) (“Hosted fork-isolation / release provenance”). Org settings, signed releases, and deploy provenance remain **OPEN** — continued inventory in [08-org-slsa-release-provenance-posture.md](08-org-slsa-release-provenance-posture.md).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `70930fee53128b6b96a0f58b92c79aab5a9d0a35` (`#300` on `main`) |
| Security Scanning (tip) | run [`46810658409`](https://github.com/Suthankan1/voltgrid/actions/runs/46810658409) (attach conclusion when complete) |
| CodeQL (tip) | run [`46810658408`](https://github.com/Suthankan1/voltgrid/actions/runs/46810658408) (attach conclusion when complete) |
| Nearest green Security Scanning | run [`46810443209`](https://github.com/Suthankan1/voltgrid/actions/runs/46810443209) on `db91c5e8` (`#294`) |

## What this cell proves (in-repo)

Static review of `.github/workflows/*.yml` on the tip, plus Mac gate:

```bash
python3 tests/infrastructure/verify-workflow-fork-isolation.py
```

| Control | Result on tip | Notes |
| --- | --- | --- |
| No `pull_request_target` | **PASS** | All workflows use `pull_request` / `push` / `schedule` only |
| No `workflow_run` chaining | **PASS** | Avoids privileged re-run of untrusted PR code |
| No repository secrets beyond `GITHUB_TOKEN` | **PASS** | Only `secrets.GITHUB_TOKEN` (Gitleaks); no deploy/cloud secrets in workflows |
| Explicit least-privilege permissions | **PASS** | Workflows declare `contents: read`; write limited to `security-events` (CodeQL / Security Scanning) |
| No `id-token: write` OIDC deploy | **PASS** | No cloud deploy provenance path wired yet |
| Checkout on sensitive jobs | **PASS** | Terraform IaC + backend SBOM set `persist-credentials: false` |

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| Workflow YAML fork-isolation hygiene (this dossier) | `FIXED` (continuous via static script) | Security / platform |
| GitHub org/repo “fork PRs cannot read secrets” admin setting | `OPEN` | Release engineer (UI evidence) |
| Required status checks / branch protection on `main` | `OPEN` | Release engineer |
| Signed release tags / SLSA provenance / deploy attestations | `OPEN` / `N/A_SCOPE` until a release pipeline exists | Security + release |
| Paid registry / AWS apply provenance | `OPEN` | Infra (no apply claimed) |

## Explicit non-claims

- Closure of [#8](https://github.com/Suthankan1/voltgrid/issues/8) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Production provenance, ECR push evidence, or AWS apply
- Waiver of VG-209 pen-test / G-series gates
- Frontend journey work (Worker C lane) or residual Mac smoke checklist (Worker A lane)
