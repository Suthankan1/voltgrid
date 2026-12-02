# Issue acceptance matrix (honest)

Dated **2026-12-02 ~12:50 Asia/Colombo**. Tip `904cf084`. Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

Classification legend: **FOUNDATION** = technical foundation + GraphQL/tip evidence on main, catalogue acceptance still pending; **UI_GAP** = software-completable chrome over landed surfaces; **HUMAN** = owner/counsel/org/infra external; **DISABLED** = live activation intentionally fail-closed; **LANDED_UI** = operator/driver chrome squash-merged this wave (acceptance still pending).

## VG milestones (#4–#10 closed — Refs only)

| Milestone | Issue | Software on main | Remaining |
| --- | --- | --- | --- |
| VG-202 | #4 CLOSED | JWT/BFF/durable session tip `#382`, dual-context revoke, denied-audit | Managed Redis/Postgres session service; IdP MFA — **HUMAN** |
| VG-203 | #5 CLOSED | Kafka/Postgres/gRPC TLS + cert rotation cells | ACM/MSK cutover; live WSS cloud — **HUMAN** |
| VG-204 | #6 CLOSED | Outbox/relay/quarantine/DLT + equal-ts `#396` + liveness seq `#397` | TOCTOU `#413` / peer-dispatch `#402` in flight; broader poison load optional |
| VG-205 | #7 CLOSED | Bounds/restore/replay/retention; auth-token row_version `#399` | Connector row_version `#408` + UNBOUNDED gap `#395` in flight; purge counsel / freeze — **HUMAN** |
| VG-206 | #8 CLOSED | SCA/IaC/SBOM/fork-isolation/disposition | Org UI signed-release / SLSA deploy provenance — **HUMAN** |
| VG-207 | #9 CLOSED | Alert fire/clear, cardinality `#324`, SLI/runbook inventories | Production paging rota; field SLOs — **HUMAN** |
| VG-208 | #10 CLOSED | Live WS matrices (auth/OOO/malformed/scheduled) | Approved physical hardware — **HUMAN** |
| VG-209 | #11 CLOSED (do not reopen) | Snapshot + blank freeze register | Owner-signed freeze; pen-test; G1–G8 — **HUMAN** |

## Catalogue IDs

| Band | IDs | UI status | DISABLED / HUMAN notes |
| --- | --- | --- | --- |
| A security/core | SEC-01..04, CORE-01, ADM-01/02 | FOUNDATION | PDPA purge counsel **HUMAN**; ADM-02 retention |
| B station ops | CORE-02..04, AUTH-01, OPS-01 | OPS-01 capability UI landed; CORE-04 trust labels optional | OPS-01 extended commands stay **DISABLED** |
| C driver/pay | DRV-01..06/10, PAY-01/05/06, OPS-05 | **LANDED_UI**: DRV-01 `#407`, DRV-02 `#409`, PAY-05 `#410`; **UI_GAP open**: DRV-05 `#414`, DRV-04 `#403` | Map tiles / payment capture **DISABLED** |
| D portals | OPS-02/03, ADM-03..05, HOST-01/02, FLT-01..03, PAY-02..04/07, DRV-08, INT-01..03 | **UI_GAP open PRs**: OPS-02 `#398`, ADM-04 `#404`, ADM-03 `#406`, FLT-01 `#401` | Partner/OCPI/live money **DISABLED** |
| E energy/micro | ENR-01/02, OPS-04, DRV-07/09/11, MIC-01 | **UI_GAP open**: OPS-04 SLA `#412` (public claims DISABLED) | Dynamic/dispatch **DISABLED** |
| F advanced | ENR-03/04, OPS-06, INT-04 | FOUNDATION | V2G/PnC/solar dispatch **DISABLED** + partner **HUMAN** |

## Closed product issues (Refs only when citing)

`#12`–`#16`, `#29`, `#32`, `#33`, `#24` and peers closed as foundation — **do not reopen**; catalogue acceptance pending under `#64`.

## Dead / replacement PRs

| Closed | Replacement | Notes |
| --- | --- | --- |
| #405 | #408 `fix/vg-205-connector-row-version` | Connector optimistic lock |
| #411 | #413 `fix/vg-204-generation-frame-toctou` | B renamed off `cursor/*` |
