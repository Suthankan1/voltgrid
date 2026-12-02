# VG-202–208 locally verifiable acceptance inventory (refresh)

Dated 2026-12-02 (Asia/Colombo). Supersedes the open-items framing in
[01-locally-verifiable-acceptance-inventory-2026-12-01.md](01-locally-verifiable-acceptance-inventory-2026-12-01.md)
for software cells that have since landed on `main`.

Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.
Does **not** close #4–#10 / #64, waive human/security gates, or authorize live
hardware, partner, OCPI, payments, or `CommercialActivationGate`.

Main tip at authoring: `de887f01` (post GraphQL batch A #283/#284/#285 and #289).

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
| VG-205 | #7 | List bounds, GraphQL workload limits, page limits/indexes/`@Version`, restore/replay boot + retention safety | Owner/counsel purge policy; release-freeze restore drill; closure of #7 |
| VG-206 | #8 | CI SCA/IaC/SBOM/CodeQL; Java advisory notes; image/IaC residual scans | Finding-by-finding Critical/High disposition register with reachability + owner exceptions; hosted fork-isolation/provenance |
| VG-207 | #9 | ServiceDown fire/clear evidence | Trace propagation + redaction under load; measured SLIs; notification/paging ownership |
| VG-208 | #10 | Durable dispatch; live WS auth/OOO/meter/revoke/observed/malformed/scheduled-drain matrices (`09`–`19`) | Approved physical hardware; RFID-on-hardware privacy; production activation |

## Accidental InMemory production stores

`rg '@Component' **/InMemory*Store*.java` on this tip: **none** in production wiring.
InMemory retained test-only. Live capture/OCPI/partner/PnC/V2G gates remain DISABLED.

## Ranked Mac-testable next slices (no GraphQL schema contention)

1. **VG-206** — Critical/High finding disposition register from CI artifacts (tip SHA).
2. **VG-207** — Trace propagation + redaction smoke (no load/SLO claim).
3. **Infra** — Terraform `plan`-only residual + runtime role evidence refresh (no apply).
4. **After remaining GraphQL PRs merge** — operator/driver UI journeys over landed surfaces (gates DISABLED).

## Explicitly do not re-land

- VG-208 live WS revoke / OBSERVED / malformed / scheduled dual-context drain (already `16`–`19`).
- VG-204 outbox ordering / scheduled relay / quarantine / DLT cells already on main.
- VG-202 directory BFF store + Ops dual-context revoke already on main.

## Not claimed

- Closure of #4–#11 or #64
- Commercial production readiness
- Enablement of any live activation mode
- Physical charger / pen-test / 5k-station load / G1–G8 human gates
