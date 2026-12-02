# VG-206 Critical/High finding disposition register

Dated 2026-12-02 (Asia/Colombo). Programme tracking Refs [#8](https://github.com/Suthankan1/voltgrid/issues/8) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only — do **not** reopen #8 or claim commercial / production closure.

This register consolidates Critical and High findings already documented under `vg-206/` into a single disposition table with reachability notes, owners, and CI artifact anchors. It does **not** authorize AWS apply, live registry pushes, or exception-based production ship without human G-series review (VG-209 / [#11](https://github.com/Suthankan1/voltgrid/issues/11)).

## Tip SHA and CI anchors

Record the tip under review and the hosted workflow runs that gate Critical/High policy. Refresh these IDs whenever the register is re-cited.

| Field | Value |
| --- | --- |
| Tip SHA (authoring base) | `de887f01232dde902610c81657f3c9383091b23f` (`#289` on `main`) |
| Security Scanning (jobs) | Gitleaks, Frontend SCA (`pnpm audit --prod`), Terraform IaC (Trivy HIGH/CRITICAL), Backend SBOM & SCA (CycloneDX + Trivy library) — workflow `.github/workflows/security-scan.yml` |
| CodeQL Analysis | `.github/workflows/codeql.yml` (`java-kotlin`, `javascript-typescript`) |
| Nearest green Security Scanning (pre-tip) | run [`46808976459`](https://github.com/Suthankan1/voltgrid/actions/runs/46808976459) on `8f4cde61` (success) |
| Nearest green CodeQL (sample) | run [`46807589304`](https://github.com/Suthankan1/voltgrid/actions/runs/46807589304) on `e9dfbdc0` (success) |
| Tip SHA Security Scanning | run [`46809384102`](https://github.com/Suthankan1/voltgrid/actions/runs/46809384102) on `de887f01` (attach conclusion when complete) |
| Tip SHA CodeQL | run [`46809383842`](https://github.com/Suthankan1/voltgrid/actions/runs/46809383842) on `de887f01` (attach conclusion when complete) |

### How to refresh run IDs

```bash
TIP=$(git rev-parse origin/main)
gh run list --branch main --workflow "Security Scanning" --limit 5 \
  --json databaseId,conclusion,headSha,url
gh run list --branch main --workflow "CodeQL Analysis" --limit 5 \
  --json databaseId,conclusion,headSha,url
# Prefer rows where headSha == TIP and conclusion == success.
```

No live AWS, paid registry, or fork-isolation claim is implied by attaching these IDs.

## Disposition vocabulary

| Disposition | Meaning |
| --- | --- |
| `FIXED` | Version/config change landed; Critical/High no longer reported by the cited scanner scope |
| `ACCEPTED_RESIDUAL` | Scanner still reports or ignore remains; documented reachability + owner; not waived for #8 close |
| `OPEN` | Still requires remediation, redeploy evidence, or human gate before release freeze |
| `N/A_SCOPE` | Outside this register’s Mac-local / CI evidence (e.g. pen-test, production provenance) |

## Java library advisories (SBOM / Trivy library)

Source: [03-java-advisory-remediation.md](03-java-advisory-remediation.md). Scanner: Trivy `0.76.2` (`sha256:8f6bb947dbc528902e11f2f5be52f7b519f6a39d5d148f41166f2040499768fb`) against CycloneDX BOMs; CI job `Backend SBOM & SCA (CycloneDX)` fails on remaining Critical/High.

| Finding IDs | Sev | Reachability (defensive) | Disposition | Owner | Evidence |
| --- | --- | --- | --- | --- | --- |
| CVE-2026-65182, CVE-2026-65637, CVE-2026-65905, CVE-2026-68525 | Critical | Embedded Tomcat HTTP on Station/Auth/Ops request boundary | `FIXED` (Tomcat 11.0.29 via Boot BOM) | Platform / station-service maintainers | `03-java-advisory-remediation.md`; CI SBOM gate |
| CVE-2026-89407, CVE-2026-89425 | High | Jackson core on OCPP/HTTP JSON paths | `FIXED` (Jackson 3.1.8) | Platform | same |
| CVE-2026-68497, CVE-2026-91776, CVE-2026-91777 | High | Jackson databind present; specific deserialization modes unverified | `FIXED` (version); residual mode review remains process note | Platform | same |
| CVE-2026-102554 | High | Guava on Auth/Station classpath; affected path exposure unverified | `FIXED` (33.8.0-android) | Platform | same |
| CVE-2026-106451 | High | LZ4 on Kafka compression path (Ops/Station) | `FIXED` (1.11.4) | Platform | same |
| CVE-2026-108106, CVE-2026-93451 | High | Snappy on Kafka compression path | `FIXED` (1.1.10.12) | Platform | same |
| CVE-2026-118259 (OpenTelemetry API 1.62.0) | Medium | Telemetry API only (not Critical/High) | Tracked but **out of Critical/High gate**; align with SDK ≥1.67.0 before claiming clean Medium | Observability | `03-java-advisory-remediation.md` |

Post-patch SBOM Critical/High counts recorded in `03`: Authorization/Operations/Station → `0 / 0` Critical/High.

## Terraform / IaC (Trivy config)

Sources: [03-terraform-ingress-and-repository-scanning.md](03-terraform-ingress-and-repository-scanning.md), [04-image-and-iac-residual-gates.md](04-image-and-iac-residual-gates.md). CI job `Terraform IaC (Trivy)` fails on HIGH/CRITICAL unless annotated.

| Finding | Sev | Reachability | Disposition | Owner | Notes |
| --- | --- | --- | --- | --- | --- |
| AWS-0054 plaintext listener | Critical | Cleared on proposed HTTPS/WSS ingress configuration | `FIXED` (plan-level) | Infra | Confirm on each `terraform plan`; no apply claimed here |
| AWS-0030 ECR scan policy | High | Cleared on proposed configuration | `FIXED` (plan-level) | Infra | Hosted registry policy evidence still `OPEN` for release |
| AVD-AWS-0053 public ALB (`internal=false`) | High | Required edge for operator HTTPS / OCPP WSS | `ACCEPTED_RESIDUAL` (`#trivy:ignore`) | Infra | Documented intentional edge; not #8 close |
| AVD-AWS-0104 HTTPS `:443` egress (Station/Ops) | Critical (Trivy class) | Public IdP/JWKS when `idp_https_egress_cidrs` empty | `ACCEPTED_RESIDUAL` (`#trivy:ignore`) until CIDRs set; prefix-list path `FIXED` in `07-…` | Infra | Supply real IdP CIDRs before production freeze |
| Unrestricted `0.0.0.0/0` service egress | Critical/High historically | Replaced with SG/port-specific rules | `FIXED` | Infra | `04-image-and-iac-residual-gates.md` |

Local HIGH/CRITICAL Trivy config gate: `python3 tests/infrastructure/verify-trivy-iac-high-critical.py` (see `04`).

## Runtime image OS / library scans

Source: [04-image-and-iac-residual-gates.md](04-image-and-iac-residual-gates.md). Local Trivy image/SBOM scans (no registry push):

| Scope | Sev gate | Disposition | Owner |
| --- | --- | --- | --- |
| `eclipse-temurin:25-jre-noble` OS | HIGH/CRITICAL = 0 | `FIXED` (scan evidence) | Platform |
| Station runtime image OS | HIGH/CRITICAL = 0 | `FIXED` (scan evidence) | Station |
| Authorization runtime image OS | HIGH/CRITICAL = 0 | `FIXED` (scan evidence) | Authorization |
| Station/Auth Java libraries via SBOM | HIGH/CRITICAL = 0 | `FIXED` (scan evidence) | Platform |

Digests recorded in `04` (local tags only). Refresh before any release freeze.

## Secret / frontend SCA / SAST gates

Source: [02-devsecops-and-supply-chain.md](02-devsecops-and-supply-chain.md).

| Gate | Critical/High policy | Disposition | Owner |
| --- | --- | --- | --- |
| Gitleaks secret scanning | Any leak fails job | `FIXED` as continuous gate (no standing Critical findings) | Security / all contributors |
| Frontend `pnpm audit --prod` | Known prod vulns fail job | `FIXED` as continuous gate (0 vulns at last dossier sample) | Frontend |
| CodeQL (`java-kotlin`, `javascript-typescript`) | New alerts triage on PR | Continuous; standing Critical/High alerts must be listed here when present | Security |
| Immutable Actions SHA pins | Supply-chain INF-003 | `FIXED` | Platform |

When CodeQL or Gitleaks reports a new Critical/High on tip, append a row here before citing VG-206 as current.

## Still OPEN for #8 / release freeze (honest residual)

| Item | Why open | Owner |
| --- | --- | --- |
| Hosted fork-isolation / release provenance | Workflow YAML hygiene **Mac-proven** in `06-…`; no premature SLSA/release wiring inventoried in `08-…` (`FIXED` continuous scripts). Org fork-secret settings, **main unprotected** (API 404), signed releases / SLSA still **OPEN** | Security + release engineer |
| Controlled SBOM gate fail→pass evidence | Mac script + fixtures in `09-…` (`FIXED` continuous); attach tip CI run IDs when citing hosted enforcement | Security / platform |
| Permanent IdP prefix-list for HTTPS egress ignores | Terraform wiring + test in `07-…` (`FIXED` when CIDRs set); empty default still `ACCEPTED_RESIDUAL`; production CIDR ownership `OPEN` | Infra |
| MSK/Kafka SG egress (if/when AWS Kafka exists) | No AWS Kafka SG yet | Infra |
| Independent penetration test / G-series | VG-209 / #11 | Human security gate |
| Tip SHA CI green attach | Refresh against current `main` tip when citing; see `06-…` for `#300` tip anchors | Fix worker / merge lead |

## Not claimed

- Closure of [#8](https://github.com/Suthankan1/voltgrid/issues/8) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Commercial production readiness or enablement of live activation modes
- AWS apply, paid registry push, or production provenance
- Waiver of VG-209 human gates
