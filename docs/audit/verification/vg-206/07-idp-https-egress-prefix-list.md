# VG-206 IdP HTTPS egress prefix-list residual

Dated 2026-12-02 (Asia/Colombo). Programme tracking Refs
[#8](https://github.com/Suthankan1/voltgrid/issues/8) and
[#64](https://github.com/Suthankan1/voltgrid/issues/64) only — do **not** reopen
#8 or claim commercial / production closure.

Closes the **Terraform wiring** portion of the OPEN cell “Permanent IdP
prefix-list for HTTPS egress ignores” from
[05-finding-disposition-register.md](05-finding-disposition-register.md). Real
IdP CIDR ownership and production freeze cutover remain **OPEN**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring base) | `6c8903be` (post `#301`–`#303`) |

## Change

| Item | Delivery |
| --- | --- |
| Variable | `idp_https_egress_cidrs` (list of IPv4 CIDRs; default `[]`) |
| Prefix list | `aws_ec2_managed_prefix_list.idp_https` when CIDRs non-empty |
| Station / Operations `:443` | Prefix-list egress when enabled; temporary `0.0.0.0/0` + `#trivy:ignore:AVD-AWS-0104` only when CIDRs empty |
| Test | `run "idp_https_prefix_list_replaces_wide_egress"` in `tests/ingress_scanning.tftest.hcl` |

## Evidence

```bash
cd infrastructure/terraform/environments/dev
terraform fmt -check -recursive
terraform init -backend=false
terraform validate
terraform test
# Expect previous ingress runs + idp_https_prefix_list_replaces_wide_egress PASS

# Or via residual wrapper:
./infrastructure/terraform/environments/dev/scripts/verify-plan-only.sh
```

With CIDRs supplied (example only — not production IdP ranges):

```hcl
idp_https_egress_cidrs = ["203.0.113.10/32", "198.51.100.0/24"]
```

Plan must create the managed prefix list and drop Station/Operations wide HTTPS
egress (so AVD-AWS-0104 ignores are not required on those rules).

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| Terraform optional IdP prefix-list wiring + test | `FIXED` (continuous via `terraform test`) | Infra |
| Default empty CIDRs (local/dev plan-only) | `ACCEPTED_RESIDUAL` (`#trivy:ignore` retained) | Infra |
| Production IdP CIDR inventory + freeze cutover | `OPEN` | Infra + IdP owner |
| AWS apply of prefix list | `OPEN` / not claimed | Infra |

## Not claimed

- Closure of [#8](https://github.com/Suthankan1/voltgrid/issues/8) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Live `terraform apply` / AWS cutover
- Specific production IdP/JWKS CIDR ownership
- Waiver of VG-209 pen-test / G-series gates
