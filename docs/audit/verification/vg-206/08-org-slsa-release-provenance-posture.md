# VG-206 — Org / SLSA / release provenance posture (Mac inventory)

- **Refs**: [#8](https://github.com/Suthankan1/voltgrid/issues/8), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (non-closing; do not reopen #8)
- **Main tip at evidence**: `66953a33` (`66953a33c29324b5c87df51580cd7d3fce61b4f7`) — post `#306`/`#307`/`#309`
- **When**: 2026-12-02 10:12 Asia/Colombo (2026-12-02T04:42Z UTC)
- **Machine**: local Mac — `gh` API + static workflow scan

Closes the **engineering inventory** portion of the residual OPEN cells left by [06-hosted-fork-isolation-and-release-provenance.md](06-hosted-fork-isolation-and-release-provenance.md) (org settings / signed releases / SLSA). Release-engineer UI flips and production attestations remain **OPEN**.

## Purpose

Separate what is already true in-repo (no premature provenance wiring) from what only a human release engineer can attach (branch protection, org fork-secret policy, signed tags, deploy attestations). Avoids inventing SLSA claims or colliding with frontend lanes (`#308` OPS-01 UI; Worker C DRV-01 `driverShellStatus` UI).

## Mac static gate

```bash
python3 tests/infrastructure/verify-workflow-fork-isolation.py
python3 tests/infrastructure/verify-release-provenance-posture.py
```

| Check | Result on tip |
| --- | --- |
| Fork-isolation YAML gate (`06-…`) | **Pass** — 10 workflow files |
| No `id-token: write` / SLSA generator / cosign / attest-build / gh-release actions | **Pass** — `verify-release-provenance-posture.py` |
| Workflow count under `.github/workflows` | **10** — service CI, CodeQL, security-scan, terraform-ci, local-observability, auth e2e only |

## GitHub API snapshot (this tip, Asia/Colombo)

| Probe | Observation | Disposition |
| --- | --- | --- |
| `GET …/branches/main/protection` | HTTP **404** — “Branch not protected” | `OPEN` — release engineer must enable protection or rulesets before freeze |
| `GET …/rulesets` | **[]** empty | `OPEN` — no rulesets yet |
| Repo `secret_scanning` | **enabled** | Good hygiene; not SLSA |
| `secret_scanning_push_protection` | **enabled** | Good hygiene; not SLSA |
| `dependabot_security_updates` | **disabled** | `OPEN` / owner choice (not claimed fixed here) |
| Release/publish workflows with attestations | **None** present | `N/A_SCOPE` until a release pipeline ADR exists |

Commands used:

```bash
gh api repos/Suthankan1/voltgrid/branches/main/protection
gh api repos/Suthankan1/voltgrid/rulesets
gh api repos/Suthankan1/voltgrid --jq '{secret_scanning, push_protection, dependabot}'
```

## Disposition (honest residual)

| Item | Disposition | Owner |
| --- | --- | --- |
| No premature OIDC/SLSA/release-attest wiring in workflows | `FIXED` (continuous via static scripts) | Security / platform |
| Required status checks / branch protection or rulesets on `main` | `OPEN` | Release engineer |
| Org/repo “fork PRs cannot read secrets” admin evidence | `OPEN` | Release engineer (UI screenshot / policy note) |
| Signed release tags / SLSA provenance / deploy attestations | `OPEN` / `N/A_SCOPE` until release pipeline ADR | Security + release |
| Paid registry / AWS apply provenance | `OPEN` | Infra (no apply claimed) |

## Coordination

- **Does not** touch `apps/operator-web` (`#308`) or driver `driverShellStatus` UI (Worker C).
- **Does not** re-land fork-isolation `#303` or IdP prefix-list `#306`.
- Gates stay **DISABLED**; no GraphQL schema edits.

## Not claimed

- Closure of #8 / #64
- Enabling branch protection from this PR (owner action)
- Fabricated SLSA/provenance attestations or signed tags
- AWS apply / ECR push evidence
- Pen-test / VG-209 gates
