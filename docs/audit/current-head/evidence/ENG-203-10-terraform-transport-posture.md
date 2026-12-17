# ENG-203-10 — Validate Terraform transport posture

| Field | Value |
| --- | --- |
| Task | `ENG-203-10` / #602 |
| Parent | #5 (VG-203) |
| Audited baseline | Cumulative tip `589e257f6e8a7fd7098f3c57470861ac921c3072` (ENG-203-09 freeze / #1213) |
| Tested SHA | `9eb173ba8007112135292a1b0c37a2b0b1495007` (signed; software + evidence) |
| Delivery tip | `c31ceacc220b7d9607cfaf609e2540396557a5ee` (pre-PR-url tip; tip advances with tracker) |
| Delivery tip (freeze) | `ed5ff9dd2fbb12af901ea0ef97e4667df24b2581` (signed) |
| Hosted CI | [Release candidate run 50055620208](https://github.com/Suthankan1/voltgrid/actions/runs/50055620208) — SUCCESS on tip `ed5ff9dd` |
| Codex | No findings on tip `ed5ff9dd2fbb12af901ea0ef97e4667df24b2581` |
| PR | [#1214](https://github.com/Suthankan1/voltgrid/pull/1214) |
| Classification | VERIFY (credit existing Terraform + ENG-203-08 reachability; add offline posture gate) |
| Disposition | No infrastructure mutation; no apply |

## Objective

Run `fmt`, `validate`, plan-equivalent offline tests and IaC scans against the checked-in Terraform tree; record authentic remote-plan status honestly; do not apply.

## Existing implementation credited

- `infrastructure/terraform/environments/dev/**` — ALB HTTPS + ACM ARN, SG allowlist, RDS private + encrypted, ECS network posture
- `.github/workflows/terraform-ci.yml` — Terraform **1.16.3**, `fmt` / `init -backend=false` / `validate` / `test`
- `.github/workflows/security-scan.yml` — `terraform-iac` Trivy HIGH/CRITICAL
- `tests/infrastructure/verify-vg203-network-reachability-policy.py` (ENG-203-08)
- `tests/infrastructure/verify-trivy-iac-high-critical.py`
- `tests/infrastructure/verify-vg203-acm-msk-cutover-posture.py`
- Documented Trivy ignores: public ALB `AVD-AWS-0053`; temporary IdP HTTPS egress `AVD-AWS-0104`

## Gap closed by this delivery

Agents without a preinstalled Terraform CLI previously had no single local gate that both (a) asserted the hosted workflow contracts and (b) ran offline terraform when the binary is available. Added `verify-vg203-terraform-transport-posture.py`.

## Acceptance mapping

| Criterion | Result |
| --- | --- |
| `terraform fmt -check -recursive` | **PASS** (Terraform 1.16.3) |
| `terraform init -backend=false` + `validate` | **PASS** |
| Offline plans via `terraform test` | **PASS** — 4/0/0 (`ingress_scanning.tftest.hcl`) |
| Authentic AWS `terraform plan` vs remote state | **BLOCKED_ENVIRONMENT** — required `acm_certificate_arn` unset; no owner-authorized AWS credentials or remote state in this Cloud Agent; **not fabricated** |
| IaC scan (Trivy HIGH/CRITICAL) | **PASS** — 0 findings; documented ignores retained |
| Trace parent criteria / record SHA + limitations | This document |
| Apply / destroy / paid provisioning | **Not performed** (forbidden) |

## Transport posture matrix (static + offline)

| Control | Evidence | Status |
| --- | --- | --- |
| ALB HTTPS listener + ACM ARN variable | `load-balancer.tf`, `variables.tf` | Config verified |
| HTTP → HTTPS redirect / no plaintext listener | Terraform tests + HCL | Config verified |
| Exhaustive SG ingress allowlist | ENG-203-08 verifier | Config verified |
| Authz / Ops `assign_public_ip=false` | service `.tf` | Config verified |
| Station `assign_public_ip=true` | `station-service.tf` | **Residual** — ingress still ALB-SG-only; live ENI OPEN |
| RDS `publicly_accessible=false`, encrypted | `database.tf` | Config verified |
| JDBC `sslmode=verify-full` (variable constraint) | `variables.tf` + task defs | Config verified |
| No `aws_msk_*` resources claimed | ACM/MSK posture verifier | Config verified |
| Live VPC reachability / ACM issue / MSK | External | **OPEN** |

### Documented IaC ignores (not suppressed silently)

| Rule | Location | Compensating control |
| --- | --- | --- |
| `AVD-AWS-0053` (public ALB) | `load-balancer.tf` | Required public edge for operator HTTPS / OCPP WSS; SG limits listeners |
| `AVD-AWS-0104` (0.0.0.0/0 :443 egress) | `security.tf` (Station/Ops when IdP prefix list empty) | Temporary until IdP CIDRs configured; prefix-list path preferred |

## Commands (local)

```sh
# Terraform 1.16.3 (matches terraform-ci.yml)
terraform fmt -check -recursive   # cwd: environments/dev
terraform init -backend=false -input=false -lockfile=readonly
terraform validate
terraform test                    # 4 passed, 0 failed

python3 tests/infrastructure/verify-vg203-terraform-transport-posture.py
python3 tests/infrastructure/verify-trivy-iac-high-critical.py
python3 tests/infrastructure/verify-vg203-network-reachability-policy.py
python3 tests/infrastructure/verify-vg203-acm-msk-cutover-posture.py
```

Artifacts: `/opt/cursor/artifacts/eng-203-10-terraform-offline.log`, `eng-203-10-trivy-iac.log`, `eng-203-10-reachability.log`

## Changes in this delivery

- `tests/infrastructure/verify-vg203-terraform-transport-posture.py` — workflow contract + static transport guards + optional offline terraform
- This evidence document
- Tracker / checkpoint updates for ENG-203-10

## Limitations / blockers

- Authentic cloud plan and apply remain owner/provider gated ([B-EXTERNAL](../../../development/completion/BLOCKERS.md)).
- Station public-IP assignment residual preserved from ENG-203-08; not changed here (network redesign out of scope for VERIFY-only posture).
- Independent human review still required ([B-GOV](../../../development/completion/BLOCKERS.md)).
- Dependabot #1211 untouched.
