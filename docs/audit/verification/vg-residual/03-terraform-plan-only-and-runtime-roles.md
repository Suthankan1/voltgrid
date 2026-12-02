# Terraform plan-only residual + runtime DB role evidence refresh

- **Refs**: [#64](https://github.com/Suthankan1/voltgrid/issues/64), [#5](https://github.com/Suthankan1/voltgrid/issues/5), [#8](https://github.com/Suthankan1/voltgrid/issues/8), [#16](https://github.com/Suthankan1/voltgrid/issues/16) (non-closing; do not reopen)
- **Main tip at evidence**: `40c5116c` (`40c5116c7ca56b3410d67bd05707f8491a28db8e`)
- **When**: 2026-12-02 09:59 Asia/Colombo (2026-12-02T04:29Z UTC)
- **Machine**: local Mac — Terraform **1.16.3**, AWS provider **6.62.0** (from lockfile)

## Scope

Repeatable **plan-only / offline** verification of `infrastructure/terraform/environments/dev` plus a pointer refresh for Station restricted runtime DB login evidence already on main. **No** `terraform apply`, no AWS API calls, no production compose credential cutover.

## Terraform offline results

Helper: `infrastructure/terraform/environments/dev/scripts/verify-plan-only.sh` (wraps the same steps as `.github/workflows/terraform-ci.yml`).

| Step | Result |
| --- | --- |
| `terraform fmt -check -recursive` | Pass |
| `terraform init -backend=false -input=false -lockfile=readonly` | Pass |
| `terraform validate` | Pass — configuration valid |
| `terraform test` (`tests/ingress_scanning.tftest.hcl`) | Pass — **3** runs (HTTPS ingress + ECR scan-on-push; empty cert expect_failures; wrong-region cert expect_failures) |

These use the mocked AWS provider in `tests/ingress_scanning.tftest.hcl` (synthetic AZs / IAM policy JSON). They exercise certificate-backed public ingress and repository scan-on-push assertions without contacting AWS.

Terraform v1.16.3
on darwin_arm64
+ provider registry.terraform.io/hashicorp/aws v6.62.0

Your version of Terraform is out of date! The latest version
is 1.17.2. You can update by downloading from https://developer.hashicorp.com/terraform/install
[0m[1mInitializing provider plugins...[0m
- Reusing previous version of hashicorp/aws from the dependency lock file
- Using previously-installed hashicorp/aws v6.62.0

[0m[1m[32mTerraform has been successfully initialized![0m[32m[0m
[0m[32m
You may now begin working with Terraform. Try running "terraform plan" to see
any changes that are required for your infrastructure. All Terraform commands
should now work.

If you ever set or change modules or backend configuration for Terraform,
rerun this command to reinitialize your working directory. If you forget, other
commands will detect it and remind you to do so if necessary.[0m
[32m[1mSuccess![0m The configuration is valid.
[0m
tests/ingress_scanning.tftest.hcl... [37min progress[0m
[0m  run "public_ingress_and_image_scanning"... [32mpass[0m[0m
  run "empty_certificate"... [32mpass[0m[0m
  run "certificate_from_another_region"... [32mpass[0m[0m
tests/ingress_scanning.tftest.hcl... [37mtearing down[0m
[0mtests/ingress_scanning.tftest.hcl... [32mpass[0m[0m

[32mSuccess![0m[0m 3 passed, 0 failed.
verify-plan-only: OK (fmt + validate + terraform test; no apply)

## Runtime DB role evidence (refresh pointer)

Still present on this tip (no production apply claimed):

| Artifact | Path |
| --- | --- |
| Runtime role migration | `services/station-service/src/main/resources/db/migration/V26__station_runtime_minimum_privileges.sql` |
| Local LOGIN bootstrap | `infrastructure/local/postgres/init-station-roles.sql` |
| Integration evidence | `RestrictedRuntimeLoginIntegrationTests` + [11-restricted-runtime-database-login.md](../vg-202/final-acceptance/11-restricted-runtime-database-login.md) |
| Audit role notes | [10-audit-runtime-database-role.md](../vg-202/final-acceptance/10-audit-runtime-database-role.md) |

Owner still applies production/compose credential cutover separately.

## Related prior Terraform evidence

- [vg-206/03-terraform-ingress-and-repository-scanning.md](../vg-206/03-terraform-ingress-and-repository-scanning.md) — ingress/ECR plan matrix + Trivy disposition notes

## Not claimed

- Live `terraform apply` / AWS cutover / ACM issuance
- Permanent disposition of residual Trivy AWS-0104 / AWS-0053 findings
- Production deployment of runtime DB compose credentials
- Closure of #5 / #8 / #16 / #64
- Commercial readiness or live activation enablement
