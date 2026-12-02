# VG-202–208 locally verifiable acceptance inventory (refresh)

Dated 2026-12-02 (Asia/Colombo). Supersedes the open-items framing in
[01-locally-verifiable-acceptance-inventory-2026-12-01.md](01-locally-verifiable-acceptance-inventory-2026-12-01.md)
for software cells that have since landed on `main`.

Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.
Does **not** close #4–#10 / #64, waive human/security gates, or authorize live
hardware, partner, OCPI, payments, or `CommercialActivationGate`.

Main tip at original authoring: `de887f01` (post GraphQL batch A #283/#284/#285 and #289).
**Refresh 2026-12-02 (Asia/Colombo):** tip `f5465836` after residual `#296`–`#309` (GraphQL drain through `#295`; residual through `#312`; `#308` may still be open).
**Refresh 2026-12-02 later (Asia/Colombo):** tip `6c8903be` after `#301`–`#303`. Mac release-freeze restore+replay evidence: [vg-205/12-release-freeze-restore-replay-drill.md](../vg-205/12-release-freeze-restore-replay-drill.md). Leave IdP HTTPS egress Trivy to infra/Worker C; leave owner/counsel retention posture to `#304` lane; leave VG-207 paging inventory to `#305` lane.
**Refresh 2026-12-02 (runbook ownership):** tip `869ff66f` after `#310`–`#323`. VG-207 SRE recovery runbook ownership inventory: [vg-207/08-sre-recovery-runbook-ownership.md](../vg-207/08-sre-recovery-runbook-ownership.md).

## Purpose

Re-rank Mac-testable residuals after GraphQL product-surface drain (batch A)
and after VG-204/205/208 software + VG-202 session/revoke + VG-203 gRPC cells
landed. Prevents re-implementing closed simulator/outbox slices.

## Evidence map (updated)

| Milestone | Issue | Locally strong on main now | Still open / not claimed here |
| --- | --- | --- | --- |
| VG-202 | #4 | JWT/HTTP matrices, BFF OIDC, durable directory BFF store (`final-acceptance/14`), Ops dual-context membership revoke (`15`), denied-audit paths, DB role notes | Managed Redis/Postgres session service; IdP MFA/recovery; full production DB-role deploy; closure of #4 |
| VG-203 | #5 | PostgreSQL TLS lifecycle; Kafka TLS + cert expiry/rotation; gRPC cert expiry/rotation (`07`) | Live WSS/proxy cloud acceptance; ACM/MSK cutover; closure of #5 |
| VG-204 | #6 | Outbox ack/recovery, multi-instance relay, same-aggregate ordering, scheduled multi-instance, quarantine/replay, DLT-unavailable + tenant receipt integrity | Broader poison/DLT load campaigns; #6 is closed — cite Refs only |
| VG-205 | #7 | List bounds, GraphQL workload limits, page limits/indexes/`@Version`, restore/replay boot + retention safety; Mac release-freeze restore+replay drill (`12-…`) | Owner/counsel purge decisions still OPEN (posture inventory `#304`); owner-signed freeze attestation; closure of #7 |
| VG-206 | #8 | CI SCA/IaC/SBOM/CodeQL; Java advisory notes; image/IaC residual scans; Critical/High disposition register (`05-…`, `#297`); fork-isolation YAML gate (`06-…`, `#303`) | Org/SLSA deploy provenance; IdP HTTPS egress prefix-list before freeze (Worker C / `#306`); closure of #8 |
| VG-207 | #9 | ServiceDown fire/clear; outbox W3C trace/redaction (`04-…`, `#298`); alert ownership (`05-…`, `#305`); local Alertmanager null receiver (`06-…`, `#309`); SLI candidate inventory (`07-…`); SRE recovery runbook ownership (`08-…`) | Trace under load; measured field SLOs; production paging rota; closure of #9 |
| VG-208 | #10 | Durable dispatch; live WS auth/OOO/meter/revoke/observed/malformed/scheduled-drain matrices (`09`–`19`) | Approved physical hardware; RFID-on-hardware privacy; production activation |

## Accidental InMemory production stores

`rg '@Component' **/InMemory*Store*.java` on this tip: **none** in production wiring.
InMemory retained test-only. Live capture/OCPI/partner/PnC/V2G gates remain DISABLED.

## Ranked Mac-testable next slices (no GraphQL schema contention)

1. ~~**VG-206** disposition register~~ — **LANDED** `#297`.
2. ~~**VG-207** trace/redaction smoke~~ — **LANDED** `#298`.
3. ~~**Infra** Terraform plan-only~~ — **LANDED** `#299`.
4. ~~**Readiness / frontend journeys / Mac smoke / fork-isolation / retention / IdP wiring / alert ownership / restore drill / Alertmanager null-receiver~~ — **LANDED** `#300`–`#307`, `#309`.
5. ~~**VG-207 SLI candidate inventory~~ — **LANDED** `#310`.
6. ~~**DRV-01 driver shell status wire~~ — **LANDED** `#311`.
7. ~~**VG-206 org/SLSA provenance posture~~ — **LANDED** `#312` (org settings / signed releases still OPEN).
8. ~~**VG-207 SRE recovery runbook ownership inventory~~ — **LANDED** (this wave; dossier `08-…`).
9. **Frontend residual** — OPS-01 remote-command capability UI wire (`#308`); further driver journeys over landed GraphQL (gates **DISABLED**).
10. **Still OPEN (not Mac-closable alone):** production IdP CIDRs; owner/counsel PDPA purge schedule; org UI / signed-release evidence; VG-209 external gates.

## Explicitly do not re-land

- VG-208 live WS revoke / OBSERVED / malformed / scheduled dual-context drain (already `16`–`19`).
- VG-204 outbox ordering / scheduled relay / quarantine / DLT cells already on main.
- VG-202 directory BFF store + Ops dual-context revoke already on main.

## Not claimed

- Closure of #4–#11 or #64
- Commercial production readiness
- Enablement of any live activation mode
- Physical charger / pen-test / 5k-station load / G1–G8 human gates
