# VG-209 — Owner-signed release-freeze attestation register

- **Refs**: [#64](https://github.com/Suthankan1/voltgrid/issues/64), [#11](https://github.com/Suthankan1/voltgrid/issues/11) only (non-closing; do not reopen #11)
- **Main tip at authoring**: `f5465836` (`f5465836f164651fd71b4a228fa1c3c845df12ac`) — post `#312`
- **When**: 2026-12-02 10:16 Asia/Colombo (2026-12-02T04:46Z UTC)

Engineering inventory for the residual “owner-signed freeze attestation” cell. **No signature is fabricated here.** Owner / release-engineer blocks below stay blank until a human signs a named tip SHA.

Companion snapshot: [01-release-readiness-snapshot.md](01-release-readiness-snapshot.md).  
Org/SLSA posture (main unprotected): [vg-206/08-org-slsa-release-provenance-posture.md](../vg-206/08-org-slsa-release-provenance-posture.md).

## Purpose

Give the release owner a single Mac-local pack of **software evidence commands** that must be re-run on the eventual freeze commit, plus empty attestation rows that only a human may complete. Separates software-complete-on-main from VG-209 externally blocked gates.

## A — Freeze tip identity (owner fills)

| Field | Value |
| --- | --- |
| Freeze tip SHA (full) | _OPEN — owner_ |
| Freeze tag / candidate name | _OPEN — owner_ |
| Asia/Colombo date of freeze attempt | _OPEN — owner_ |
| Attestor name / role | _OPEN — owner_ |

## B — Mac software evidence pack (re-run on freeze tip)

Record tip SHA, then run. Gates stay **DISABLED**. Do **not** set `DATA_RETENTION_PURGE_ENABLED=true`.

```bash
TIP=$(git rev-parse HEAD)

# Residual dual-context + VG-207 + Terraform plan-only
./docs/audit/verification/vg-residual/scripts/run-mac-residual-smoke.sh

# VG-205 release-freeze restore + retention fail-closed
./docs/audit/verification/vg-205/scripts/run-release-freeze-restore-drill.sh

# VG-208 live WS auth revoke-on-retry matrix
cd services/station-service
./mvnw -Dtest=OcppWebSocketSimulatorAuth01RevocationIntegrationTests test

# VG-206 workflow posture (no premature SLSA / fork weakening)
cd ../..
python3 tests/infrastructure/verify-workflow-fork-isolation.py
python3 tests/infrastructure/verify-release-provenance-posture.py

# Optional offline Postgres dump/restore lab
./integration-tests/postgresql-restore/run.sh
```

| Pack | Dossier | Freeze tip result (owner) |
| --- | --- | --- |
| Dual-context + VG-207 + Terraform | `vg-residual/06-…` | _OPEN_ |
| Restore + retention fail-closed | `vg-205/12-…` | _OPEN_ |
| Live WS revoke-on-retry | `vg-208/20-…` | _OPEN_ |
| Fork-isolation + release-provenance static | `vg-206/06-…` + `08-…` | _OPEN_ |

## C — Owner / counsel / security sign-off (human only)

| Gate | Status | Attestor / evidence link |
| --- | --- | --- |
| Critical/High findings resolved or accepted with residual risk | _OPEN_ | |
| Main branch protection / rulesets enabled | _OPEN_ (API showed unprotected at `#312` tip) | |
| IdP HTTPS egress CIDRs set for production freeze | _OPEN_ | |
| Retention purge schedule + PDPA counsel | _OPEN_ (`vg-205/11-…`) | |
| Independent penetration test report attached | **BLOCKED** | |
| Bounded 5k-station load / recovery evidence | **BLOCKED** | |
| G1–G8 / a11y / usability owner sign-off | **BLOCKED** | |
| Commercial / public environment READY | **NOT READY** | |

## D — Explicit non-claims

- Closure of #11 / #64 or commercial production readiness
- Fabricated pen-test, load, or G-series evidence
- Enabling live partner/OCPI/payments/`CommercialActivationGate`/hardware/V2G/PnC
- Enabling branch protection from this document alone

## Coordination

- Does **not** touch `apps/**` (OPS-01 `#308` / driver UI lanes).
- Does **not** edit residual inventory `02-…` / checklist `04-…` while `#313` is open.
