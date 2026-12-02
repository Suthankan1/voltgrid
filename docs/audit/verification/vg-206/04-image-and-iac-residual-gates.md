# VG-206 image and IaC residual gates

Dated 2026-12-01 (Asia/Colombo). Residual supply-chain/IaC acceptance for [#8](https://github.com/Suthankan1/voltgrid/issues/8) (Refs only; do not reopen).

## Terraform egress least privilege

Replaced unrestricted `0.0.0.0/0` / `-1` egress on Station, Authorization, and Operations security groups with destination-specific rules:

| Service | Egress |
| --- | --- |
| Station | PostgreSQL SG `:5432`, Authorization SG `:9090`, HTTPS `:443` (JWKS) |
| Authorization | PostgreSQL SG `:5432` |
| Operations | PostgreSQL SG `:5432`, Station SG `:8080`, HTTPS `:443` (JWKS) |

Intentional residuals annotated with `#trivy:ignore`:

- `AVD-AWS-0053` on the public ALB (`internal = false`) — required edge for operator HTTPS / OCPP WSS.
- `AVD-AWS-0104` on Station/Operations HTTPS `:443` — retained **only when**
  `idp_https_egress_cidrs` is empty; set CIDRs to switch to a managed prefix list
  (see [07-idp-https-egress-prefix-list.md](07-idp-https-egress-prefix-list.md)).

## Evidence

```bash
terraform -chdir=infrastructure/terraform/environments/dev validate
# Success! The configuration is valid.

docker run --rm -v "$PWD/infrastructure/terraform/environments/dev:/terraform:ro" \
  aquasec/trivy@sha256:8f6bb947dbc528902e11f2f5be52f7b519f6a39d5d148f41166f2040499768fb \
  config --severity HIGH,CRITICAL --exit-code 42 --format table /terraform
# Misconfigurations: 0 (HIGH/CRITICAL clean after ignores)

python3 tests/infrastructure/verify-trivy-iac-high-critical.py
```

CI: `security-scan.yml` job `terraform-iac` enforces the same HIGH/CRITICAL Trivy config gate on PRs/pushes.

## Remaining runtime image scopes

Station and Authorization runtime images were built from packaged jars on `eclipse-temurin:25-jre-noble` and scanned with Trivy `0.76.2` (digest `sha256:8f6bb947dbc528902e11f2f5be52f7b519f6a39d5d148f41166f2040499768fb`):

| Scope | Method | HIGH/CRITICAL |
| --- | --- | --- |
| `eclipse-temurin:25-jre-noble` OS | `trivy image --pkg-types os` | 0 |
| Station runtime image OS (`ubuntu 24.04`, 108 pkgs) | `trivy image --input` tar `--pkg-types os` | 0 |
| Authorization runtime image OS (`ubuntu 24.04`, 108 pkgs) | same | 0 |
| Station Java libraries (CycloneDX SBOM) | `trivy sbom --pkg-types library` | 0 |
| Authorization Java libraries (CycloneDX SBOM) | same | 0 |

Image digests from this run:

- `voltgrid/station-service:vg206-scan` → `sha256:0f6dc3c2572b0f33fdb5aaebc84cfc72682d74c2d511df422dcb5f4daaa5ace3`
- `voltgrid/authorization-service:vg206-scan` → `sha256:26158491e0d409672f2fdccc81552e111cb6f32ff13da37cb204040cf72a1faf`

No AWS apply, paid registry push, or production provenance claim.

## Not claimed

- Hosted fork-isolation / release provenance verification
- MSK/Kafka egress (no AWS Kafka SG yet)
- Production IdP CIDR inventory / freeze cutover (wiring landed in `07-…`; empty default still ignores)
- Closure of #8
