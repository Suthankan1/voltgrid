# Production-readiness execution plan

Dated 2026-12-01 (Asia/Colombo). Continuous engineering plan for master tracking issue [#64](https://github.com/Suthankan1/voltgrid/issues/64).

Base inventory taken from `main` at `b1ce742dbfc57578c96e181431a52cb641a6b6af` (audit reference SHA; always re-verify tip before each PR).

This plan does **not** claim commercial production readiness, VG-209 closure, or waiver of human/security/external gates. Live partner/OCPI/payments/`CommercialActivationGate`/hardware dispatch remain **DISABLED**.

## Classification key

| Label | Meaning |
|---|---|
| not implemented | No durable implementation found |
| foundation | Schema/API stubs or gated DISABLED code only |
| partial | Real path exists; known gaps remain |
| functional | Works for intended non-prod / sandbox path |
| production-engineering complete | Engineering acceptance criteria met in-repo |
| externally blocked | Waiting on owner/partner/pen-test/load/usability |
| independently accepted | External acceptance evidence attached |

## Current inventory (high level)

| Track | Status | Notes / next engineering slice |
|---|---|---|
| VG-201 core hardening | production-engineering complete (historical) | Do not reopen #3; residual disposition in `docs/audit/verification/vg-201/` |
| VG-204 outbox / multi-instance | **production-engineering complete** | Ordering + scheduled multi-instance + backoff/quarantine/replay (#185–#187) and DLT-unavailable + tenant receipt integrity (#188) on main. |
| VG-205 GraphQL/data bounds | partial | Page bounds/indexes/`@Version` (#189) + restore/replay boot + retention safety (#190) on main. Production purge still owner/counsel gated. |
| VG-208 OCPP | partial | Software slices #191–#201 + re-lands #205/#208/#209 on main (fail-closed, live WS matrices, dual-context drain). Hardware still external. |
| VG-202 security/sessions | partial | Durable BFF directory store + Ops dual-context revoke on main; OIDC/RBAC/device gaps remain; never reopen #4 |
| VG-203 TLS / network | partial | Never reopen #5 |
| VG-206 supply chain | partial | Disposition register `#297` + fork-isolation `06-…` + IdP HTTPS prefix-list wiring `07-…`; org/SLSA + production IdP CIDRs still open; never reopen #8 |
| VG-207 ops/observability | partial | Trace/redaction `#298`, alert ownership `#305`, local Alertmanager `#309`, SLI candidates `07-…`, SRE recovery runbook ownership `08-…`; measured load SLOs still open; never reopen #9 |
| DB roles / Terraform | partial (plan-only verified) | Offline fmt/validate/terraform test on tip; runtime role migrations on main; no live apply (`vg-residual/03-…`) |
| Accidental in-memory production stores | **production-engineering complete** (gated domains) | All former production `@Component` InMemory* stores replaced by JPA on main through #234/#243; InMemory retained test-only. Live capture/OCPI/partner/PnC/V2G gates remain DISABLED. |
| Phase B–F product capabilities | foundation → partial | Prefer real integration over foundation-only claims; keep activation gates DISABLED |
| Frontend real journeys | partial | OPS-01/AUTH-01/DRV-04/DRV-05 on main; DRV-02 discoverSites GraphQL rebasing; driver/operator journeys still incomplete vs catalogue |
| Load / resilience / VG-209 gates | externally blocked | Pen-test, 5k-station load, G1–G8 owner/a11y/usability |

## Closed-issue policy

- Never reopen #4–#10 or #12–#16.
- Use `Refs #N` only (never `Closes`/`Fixes`) for those closed milestones.
- Keep [#64](https://github.com/Suthankan1/voltgrid/issues/64) open until genuine programme completion.
- Issue [#6](https://github.com/Suthankan1/voltgrid/issues/6) (VG-204) is **CLOSED** — cite with `Refs #6` / `Refs #64` only.

## Execution order (this programme)

1. **FIRST PR (in progress):** VG-204 same-aggregate outbox ordering (BUG-006)
   - Failing regression: concurrent claim of E1/E2 same aggregate while E3 other aggregate remains eligible
   - Smallest correct DB-backed head-of-aggregate claim (`NOT EXISTS` earlier unpublished sibling + `FOR UPDATE SKIP LOCKED`)
   - ADR; index for claim path; verification note under `docs/audit/verification/vg-204/`
2. VG-204 remainder: scheduler/multi-instance residual, failure/retry/DLT/quarantine completeness, replay/observability gaps vs acceptance on #6 body
3. VG-204/205/208 software cells + VG-202 BFF/ops-revoke + VG-203 gRPC expiry cells are on main — do not re-land (see `vg-residual/02-…`).
4. Mac residual wave `#296`–`#299` on main; checklist `vg-residual/04-…`. Next: Phase B–F/frontend journeys after remaining GraphQL PRs merge (`#295`+; frontend lane); load/resilience/VG-209 remain external.

## Safety rails

- No live production deploy, destructive Terraform apply, real payments/refunds/payouts, physical charger outside authorized test, V2G/solar dispatch, live Plug&Charge, or fabricated counsel/pen-test evidence.
- Auto-merge only when CI green and these safety rules hold.

## Progress log

| When (Asia/Colombo) | Main SHA before | Action |
|---|---|---|
| 2026-12-01 ~14:47 | `b1ce742dbfc57578c96e181431a52cb641a6b6af` | Inventory authored; starting VG-204 same-aggregate outbox ordering PR |
| 2026-12-01 | `b1ce742dbfc57578c96e181431a52cb641a6b6af` | Implemented BUG-006 head-of-aggregate claim + ADR 0017 + regression tests on branch `fix/vg-204-same-aggregate-outbox-ordering` |
| 2026-12-01 ~14:55 | `7e7d35f09518afb0e0179f09c54bc196a3cef537` | #185 merged; starting independently scheduled multi-instance relay evidence (VOL-70) |
| 2026-12-01 ~14:59 | `8d1a0411885cff3fdb55bf0ddb8f36341a568cf3` | #186 merged; VOL-71 station-side backoff/quarantine/authorized replay PR |
| 2026-12-01 ~15:03 | `6e9f90c21ca42cb728b745011b90b58d3a6dc74e` | #187 merged (verified); VOL-72 ops DLT-unavailable + tenant receipt integrity |
| 2026-12-01 ~15:20 | `a3cd55a` / tip before #189 | #188 merged; VG-205 page limits/indexes/optimistic lock PR |
| 2026-12-01 ~15:50 | `1e02cb97f531f2e4b7f50b5aefbceb7b151bcebf` | #189 merged (verified); starting restore/replay boot + retention safety |
| 2026-12-01 ~15:55 | `6d2bdcafc1b6ccc38aba0cd2d8f34c5435ab3804` | #190 merged; starting VG-208 missing AuthorizationClient fail-closed |
| 2026-12-01 ~18:50 | `23d3e66` (post #201/#205/#208/#209) | VG-208 software slices complete on main; starting OPS-02 PostgreSQL ticket store (Priority Two in-memory residual) |
| 2026-12-01 ~20:15 | `fb94ceb` (post #234 PAY-03) | Priority Two InMemory→JPA store arc complete on main; next: CI oversize flake harden + OPS-01 operator remote-command UI |
| 2026-12-01 ~21:00 | `a129540` (post #245/#246) | OPS-01 UI + AUTH-01 token GraphQL/UI on main; starting DRV-04 driver command GraphQL surface (fail-closed) |
| 2026-12-01 ~21:08 | `4dbe45e` (post #247/#251) | #247 DRV-04 + #251 DRV-05 merged; rebasing #250 DRV-02 discoverSites onto main |
| 2026-12-02 ~09:55 | `de887f01` (post #283/#284/#285/#289) | GraphQL batch A + INT-02 on main; residual inventory refresh `vg-residual/02-…`; next Mac slices: VG-206 finding disposition → VG-207 trace/redaction smoke → Terraform plan-only |
| 2026-12-02 ~10:00 | `40c5116c` | Infra Terraform plan-only residual: offline verify script + `vg-residual/03-…`; no apply |
| 2026-12-02 ~10:05 | `db91c5e8` (post #294/#296–#299) | Residual wave `#296`–`#299` on main; production-readiness checklist `vg-residual/04-…` (Ops dual-context landed cell; VG-209 external gates still BLOCKED) |
| 2026-12-02 ~10:10 | `70930fee` (post #295/#300) | GraphQL drain complete; VG-206 fork-isolation YAML inventory + static gate `vg-206/06-…` (org/SLSA provenance still OPEN) |
| 2026-12-02 ~10:15 | `6de24db8` (post #305) | VG-207 alert/notification route ownership inventory `05-…` + static gate (Alertmanager/production paging still OPEN) |
| 2026-12-02 ~10:16 | `6de24db8` (post #305 tip) | IdP HTTPS egress managed prefix-list wiring + terraform test (`vg-206/07-…`); empty default still ACCEPTED_RESIDUAL |
| 2026-12-02 ~10:20 | `1b2a5eef` / `66953a33` | Local Alertmanager `#309` + VG-205 restore drill `#307` on main; VG-207 SLI candidate inventory `07-…` (no measured load/SLO claim) |
| 2026-12-02 ~10:55 | `869ff66f` (post `#323`) | VG-207 SRE recovery runbook ownership inventory `08-…` + static gate (production rota / paid paging still OPEN) |
