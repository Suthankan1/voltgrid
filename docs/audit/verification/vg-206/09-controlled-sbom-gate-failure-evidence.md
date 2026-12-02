# VG-206 controlled SBOM gate-failure evidence

Dated 2026-12-02 (Asia/Colombo). Programme tracking Refs [#8](https://github.com/Suthankan1/voltgrid/issues/8) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only — do **not** reopen #8 or claim commercial / production closure.

Closes the **Mac-executable** residual called out in [03-java-advisory-remediation.md](03-java-advisory-remediation.md): a controlled Trivy policy check must exit **42** on a prior/vulnerable Authorization-shaped SBOM and exit **0** on a clean fixture, matching the Backend SBOM & SCA job in `security-scan.yml`.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `775e5991` (`775e59919d37365f672de13f62b33e728e15e3d9`) — post `#325` |
| Pinned Trivy | `aquasec/trivy@sha256:8f6bb947dbc528902e11f2f5be52f7b519f6a39d5d148f41166f2040499768fb` (0.76.2) |

## What this cell proves

```bash
python3 tests/infrastructure/verify-controlled-sbom-gate-failure.py
```

| Check | Result | Notes |
| --- | --- | --- |
| `security-scan.yml` wires `--exit-code 42` + `HIGH,CRITICAL` on Terraform IaC **and** Backend SBOM | **PASS** (static) | Same pin + `persist-credentials: false` |
| Known-bad fixture (`tomcat-embed-core` **11.0.24**) | **exit 42** | 4× Critical CVEs from dossier `03` baseline (CVE-2026-65182 / 65637 / 65905 / 68525) |
| Known-clean fixture (empty components) | **exit 0** | Confirms gate is not stuck-fail |

Fixtures live under `tests/fixtures/vg-206-sbom-gate/`. The known-bad BOM is a minimal CycloneDX stand-in for the **prior** Authorization SBOM severity posture documented in `03-…` (not a full historical export).

## Disposition

| Item | Disposition | Owner |
| --- | --- | --- |
| Controlled fail→pass SBOM gate evidence (this dossier) | `FIXED` (Mac continuous script) | Security / platform |
| Hosted workflow green on tip / fork behavior screenshots | `OPEN` (attach CI run IDs when citing) | Fix worker / merge lead |
| Org fork-secret UI / main branch protection / SLSA | `OPEN` | Release engineer (`08-…`) |

## Explicit non-claims

- Closure of [#8](https://github.com/Suthankan1/voltgrid/issues/8) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Live AWS apply, paid registry push, or production provenance
- Re-introduction of vulnerable Tomcat into service POMs
- Worker B quarantine / Worker C same-aggregate / malformed / BFF lanes
