# VG-206 Verification

This directory contains verification evidence for Milestone **VG-206: DevSecOps and supply-chain security gates** ([Issue #8](https://github.com/Suthankan1/voltgrid/issues/8)).

## Reports

- [02-devsecops-and-supply-chain.md](02-devsecops-and-supply-chain.md) — GitHub Actions immutable SHA pinning, least-privilege permissions, concurrency controls, Gitleaks secret scanning, frontend SCA (pnpm audit), CycloneDX SBOM generation, and CodeQL SAST integration.
- [03-java-advisory-remediation.md](03-java-advisory-remediation.md) — Java dependency fixes, manifest scan results and remaining supply-chain acceptance.
- [Development ingress and ECR verification](03-terraform-ingress-and-repository-scanning.md) covers HTTPS routing, mock-provider plans, and the Terraform findings before and after the change.
- [04-image-and-iac-residual-gates.md](04-image-and-iac-residual-gates.md) — Egress least-privilege, Trivy IaC HIGH/CRITICAL CI gate, Station/Authorization runtime image residual scans.
- [05-finding-disposition-register.md](05-finding-disposition-register.md) — Critical/High finding disposition register with reachability, owners, and CI run anchors (does not close #8).
- [06-hosted-fork-isolation-and-release-provenance.md](06-hosted-fork-isolation-and-release-provenance.md) — Workflow YAML fork-isolation inventory + static Mac gate; org/SLSA provenance still OPEN.
- [07-idp-https-egress-prefix-list.md](07-idp-https-egress-prefix-list.md) — Optional IdP/JWKS managed prefix-list wiring + terraform test; empty default keeps AVD-AWS-0104 ignore.
- [08-org-slsa-release-provenance-posture.md](08-org-slsa-release-provenance-posture.md) — Org/SLSA/release provenance posture inventory + static gate; branch protection still OPEN.
- [09-controlled-sbom-gate-failure-evidence.md](09-controlled-sbom-gate-failure-evidence.md) — Controlled Trivy SBOM fail(42)/pass(0) Mac evidence + workflow exit-code static gate.
- [10-iac-finding-disposition-tip.md](10-iac-finding-disposition-tip.md) — Terraform/IaC disposition tip regression + static contract (avoids `#329` SBOM gate-failure lane).
