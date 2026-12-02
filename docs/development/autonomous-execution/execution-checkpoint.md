# Execution checkpoint — continuous software drain

Dated **2026-12-02 ~12:35 Asia/Colombo**.

| Field | Value |
| --- | --- |
| `origin/main` | `0388505624bfa2ccce2d464801469815a32588e3` |
| Open PRs | **0** (pre-drain of next UI wave) |
| #64 | **OPEN** |
| Merge Lead CLEAN | frontend `test` + docs_core (SCA/Trivy/GG); Java Unit+IT; Gitleaks license fail waived if those green |

## Top next software slices (≥4, independently executable)

| # | Slice | Evidence that chrome is still open | Target paths |
| --- | --- | --- | --- |
| 1 | **OPS-02** operator ticket triage UI | `docs/audit/verification/ops-02/04-incident-ticket-tip-regression.md` — “Operator UI triage queue chrome” | `apps/operator-web` → `/admin/tickets`; Operations GraphQL `operationalTickets` / partner mode |
| 2 | **OPS-03** notification outbox UI | `docs/audit/verification/ops-03/03-notification-graphql-surface.md` — paid providers not claimed; no operator chrome | `/admin/notifications`; `notificationProviderStatus` + `notificationOutbox` |
| 3 | **ADM-03** complaint support status UI | `docs/audit/verification/adm-03/02-complaint-graphql-surface.md` — “Trilingual driver UI / agent queue” not claimed | `/admin/complaints`; `complaintSupportStatus` (SLA timers stay off) |
| 4 | **HOST-01** host-owned sites read UI | `docs/audit/verification/host-01/03-host-portal-graphql-surface.md` — “Host UI shell” not claimed | `/admin/host-sites`; `hostPortalStatus` + `hostOwnedSites` (finance DISABLED) |
| 5 | **FLT-01** fleet portal read UI (follow-on) | `docs/audit/verification/flt-01/04-fleet-portal-tip-regression.md` | Fleet GraphQL status + assignments; finance DISABLED |
| 6 | **DRV-02/06** driver discovery/history chrome (follow-on) | `docs/audit/verification/vg-residual/05-frontend-journeys-landed-surfaces.md`; DRV-02/06 “Not claimed” PWA chrome | `apps/driver-web` beyond policy libs |

## Explicit non-goals this wave

- Inventing freeze signatures or closing `#64`
- Enabling CommercialActivationGate / paid messaging / OCPI live sync / V2G / PnC / map tiles
- Tip-sync empty PRs; closing product issues `#4`–`#10` / `#12`–`#16` (already closed — Refs only)

## Drain order

1. Open single-commit PRs for slices 1–4 while prior CI runs.
2. Squash-merge when CLEAN; rebase peers onto new tip.
3. Continue FLT-01 / driver chrome until only [human-external-gates.md](human-external-gates.md) remain.
