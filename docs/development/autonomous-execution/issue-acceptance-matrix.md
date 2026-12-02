# Issue acceptance matrix (honest)

Dated **2026-12-02 ~12:35 Asia/Colombo**. Tip `03885056`. Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

Classification legend: **FOUNDATION** = technical foundation + GraphQL/tip evidence on main, catalogue acceptance still pending; **UI_GAP** = software-completable chrome over landed surfaces; **HUMAN** = owner/counsel/org/infra external; **DISABLED** = live activation intentionally fail-closed.

## VG milestones (#4–#10 closed — Refs only)

| Milestone | Issue | Software on main | Remaining |
| --- | --- | --- | --- |
| VG-202 | #4 CLOSED | JWT/BFF/durable session tip `#382`, dual-context revoke, denied-audit | Managed Redis/Postgres session service; IdP MFA — **HUMAN** |
| VG-203 | #5 CLOSED | Kafka/Postgres/gRPC TLS + cert rotation cells | ACM/MSK cutover; live WSS cloud — **HUMAN** |
| VG-204 | #6 CLOSED | Outbox/relay/quarantine/DLT tips | Broader poison load — optional engineering |
| VG-205 | #7 CLOSED | Bounds/restore/replay/retention fail-closed | Owner/counsel purge schedule; freeze attestation — **HUMAN** |
| VG-206 | #8 CLOSED | SCA/IaC/SBOM/fork-isolation/disposition | Org UI signed-release / SLSA deploy provenance — **HUMAN** |
| VG-207 | #9 CLOSED | Alert fire/clear, cardinality `#324`, SLI/runbook inventories | Production paging rota; field SLOs — **HUMAN** |
| VG-208 | #10 CLOSED | Live WS matrices (auth/OOO/malformed/scheduled) | Approved physical hardware — **HUMAN** |
| VG-209 | #11 CLOSED (do not reopen) | Snapshot + blank freeze register | Owner-signed freeze; pen-test; G1–G8 — **HUMAN** |

## Catalogue IDs (all FOUNDATION unless noted)

| Band | IDs | UI_GAP (software next) | DISABLED / HUMAN notes |
| --- | --- | --- | --- |
| A security/core | SEC-01..04, CORE-01, ADM-01/02 | — | PDPA purge counsel **HUMAN**; ADM-02 retention |
| B station ops | CORE-02..04, AUTH-01, OPS-01 | CORE-04 trust labels; AUTH-01 tokens UI landed | OPS-01 extended commands stay **DISABLED** |
| C driver/pay | DRV-01..06/10, PAY-01/05/06, OPS-05 | Driver PWA chrome; discovery/history journeys | Map tiles / payment capture **DISABLED** |
| D portals | OPS-02/03, ADM-03..05, HOST-01/02, FLT-01..03, PAY-02..04/07, DRV-08, INT-01..03 | **OPS-02 tickets, OPS-03 notifications, ADM-03 complaints, HOST-01 host sites, FLT-01 fleet** | Partner/OCPI/live money **DISABLED** |
| E energy/micro | ENR-01/02, OPS-04, DRV-07/09/11, MIC-01 | Optional analytics chrome | Dynamic/dispatch **DISABLED** |
| F advanced | ENR-03/04, OPS-06, INT-04 | — | V2G/PnC/solar dispatch **DISABLED** + partner **HUMAN** |

## Closed product issues (Refs only when citing)

`#12`–`#16`, `#29`, `#32`, `#33`, `#24` and peers closed as foundation — **do not reopen**; catalogue acceptance pending under `#64`.
