# Human / external gates (do not fake)

Dated **2026-12-02 ~13:00 Asia/Colombo**. Tip `64293662`. Agents **must not** invent signatures, counsel approvals, partner contracts, or hardware evidence.

| Gate | Owner | Evidence path | Status |
| --- | --- | --- | --- |
| Owner-signed freeze attestation | Release owner | `docs/audit/verification/vg-209/02-owner-signed-freeze-attestation.md` (blank A/C rows) | **OPEN** |
| VG-209 pen-test / G1–G8 human validation | Security + UX owner | `docs/redesign/acceptance-criteria.md`; `docs/audit/verification/vg-209/` | **OPEN** |
| PDPA retention / purge counsel schedule | Counsel + owner | `docs/compliance/`; ADM-02 posture docs | **OPEN** |
| Org branch protection / signed releases / SLSA deploy provenance | Org admin | `docs/audit/verification/vg-206/08-org-slsa-release-provenance-posture.md` | **OPEN** |
| IdP production CIDRs / ACM·MSK cutover | Infra owner | `docs/audit/verification/vg-206/07-idp-https-egress-prefix-list.md`; VG-203 ACM notes | **OPEN** |
| Production paging rota | SRE owner | `docs/audit/verification/vg-207/05-alert-paging-ownership.md` (+ runbook `08`) | **OPEN** |
| Licensed payment / bank / LANKAQR contracts | Finance + counsel | `docs/product/commercial-readiness.md` | **OPEN** — capture stays **DISABLED** |
| OCPI/partner live traffic | Partner manager | INT-01..03 verification “Not claimed” | **OPEN** — sync **DISABLED** |
| Physical charger / ISO 15118 / V2G utility program | Hardware + utility | VG-208 / ENR-04 / INT-04 | **OPEN** — activation **DISABLED** |
| Map tile / geocoder license | Product | DRV-02 `mapProviderMode=DISABLED` | **OPEN** |
| Trilingual legal/safety copy sign-off | Native reviewers | DRV-10; commercial-readiness safety languages | **OPEN** |
| CommercialActivationGate enablement | Owner | HOST-02 / OPS-01 UI notes | **OPEN** — **unwired** |
| Public SLA / uptime claims | Product + counsel | OPS-04 UI fail-closed (`#412`) | **OPEN** — claims stay **DISABLED** |

Software agents continue draining **UI_GAP** and test/docs residuals until only this list remains. Never mark these CLOSED from CI green alone.
