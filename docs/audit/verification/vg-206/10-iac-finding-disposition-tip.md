# VG-206 IaC finding disposition tip regression

Dated 2026-12-02 (Asia/Colombo). Residual supply-chain acceptance for [#8](https://github.com/Suthankan1/voltgrid/issues/8) (Refs only; do not reopen). Programme tracking Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64).

Tip-refreshes the **Terraform / IaC (Trivy config)** disposition slice from [05-finding-disposition-register.md](05-finding-disposition-register.md) after IdP HTTPS egress prefix-list wiring (`07-…`, `#306`), org/SLSA posture (`08-…`, `#312`), and unrelated transport inventory `#328`. Does **not** re-open the SBOM controlled-failure lane (`09-…` / `#329`) or claim AWS apply.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `07751620` (post `#344`/`#345` on `main`) |

## IaC disposition rows (still current on tip)

| Finding | Disposition on tip | Anchor |
| --- | --- | --- |
| AWS-0054 plaintext listener | `FIXED` (plan-level HTTPS listener) | `load-balancer.tf` + `03-terraform-ingress-…` |
| AWS-0030 ECR scan policy | `FIXED` (plan-level); hosted registry evidence `OPEN` | `03-…` |
| AVD-AWS-0053 public ALB | `ACCEPTED_RESIDUAL` (`#trivy:ignore`) | `load-balancer.tf` |
| AVD-AWS-0104 HTTPS `:443` egress | `ACCEPTED_RESIDUAL` while `idp_https_egress_cidrs` empty; prefix-list path `FIXED` | `security.tf` + `07-…` |
| Historic `0.0.0.0/0` service egress | `FIXED` (SG/port-specific rules) | `04-…` |

## Automated Mac evidence

```bash
python3 tests/infrastructure/verify-vg206-iac-disposition-contract.py
```

Static contract (no Docker / no AWS):

1. `#trivy:ignore:AVD-AWS-0053` remains on the public ALB resource.
2. `#trivy:ignore:AVD-AWS-0104` remains on Station/Operations HTTPS egress (empty-CIDR path).
3. `idp_https_egress_cidrs` variable + prefix-list wiring symbols remain in `environments/dev`.
4. CI workflow still declares the `terraform-iac` Trivy HIGH/CRITICAL job.
5. Disposition register (`05-…`) still lists the five IaC rows above with the expected disposition tokens.
6. Local gate script `verify-trivy-iac-high-critical.py` remains present (Docker scan not invoked here).

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| IaC disposition tip contract + dossier (this cell) | `FIXED` (docs + static gate) | Infra / security |
| Production IdP CIDRs (clear AVD-AWS-0104 ignores) | `OPEN` | Infra |
| Hosted registry / org fork / SLSA evidence | `OPEN` | Security + release |
| Controlled SBOM fail/pass evidence | Separate lane `#329` | Do not collide |

## Explicit non-claims

- Closure of [#8](https://github.com/Suthankan1/voltgrid/issues/8) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- AWS apply, paid registry push, or production provenance
- Edits to `#329` SBOM fixtures / gate-failure script
- Re-land of `#306`/`#312` cells already on main
