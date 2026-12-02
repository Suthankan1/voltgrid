# Execution checkpoint — continuous software drain

Dated **2026-12-02 ~12:50 Asia/Colombo**.

| Field | Value |
| --- | --- |
| `origin/main` | `904cf08423ce66bfb693f888c25043663aa1db8f` |
| #64 | **OPEN** |
| Merge Lead CLEAN | frontend `test` + docs_core (SCA/Trivy/GG); Java Unit+IT; Gitleaks license fail waived if those green |

## Landed this wave (do not re-open as gaps)

| PR | Slice | Merge SHA |
| --- | --- | --- |
| #396 | VG-204 equal-timestamp fail-closed | `d109e3c7` |
| #399 | VG-205 auth-token row_version | `fa7612d3` |
| #407 | DRV-01 driver PWA chrome | `34adced3` |
| #397 | VG-204 liveness status sequence | `3ce153fa` |
| #409 | DRV-02 discoverSites list | `15a78aab` |
| #410 | PAY-05 receipt download UX | `904cf084` |

## Open drain — squash when true CLEAN

| PR | Tip (as of ledger) | Slice | Gate |
| --- | --- | --- | --- |
| #398 | `2859eb56` | OPS-02 tickets UI | FE `test` + docs_core |
| #401 | `56d239e6` | FLT-01 fleet portal UI | FE `test` + docs_core |
| #404 | `d935c01c` | ADM-04 fraud risk UI | FE `test` + docs_core |
| #406 | `dc4b22f8` | ADM-03 complaint intake UI | FE `test` + docs_core |
| #412 | `28bb9a0f` | OPS-04 SLA analytics UI | FE `test` + docs_core (public claims DISABLED) |
| #408 | `d828ed01` | VG-205 connector row_version | Unit + IT |
| #413 | `52e02cba` | VG-204 generation→frame TOCTOU | Unit + IT (replaces #411) |
| #395 | `d421293a` | VG-205 UNBOUNDED_SEQUENCE_GAP | Unit + IT |
| #402 | `c9c380a4` | VG-204 peer-session dispatch defer | Unit fail + CONFLICTING — rebase/fix |
| #403 | `087d4c0b` | DRV-04 SIMULATOR dispatch path (retipped) | Unit + IT in flight |
| #414 | `72cffb91` | DRV-05 poll-only live session UI | FE `test` + docs_core |

## Explicit non-goals

- Inventing freeze signatures or closing `#64`
- Enabling CommercialActivationGate / paid messaging / OCPI live sync / V2G / PnC / map tiles / public SLA claims
- Merging dead #405 / #411
- Tip-sync empty PRs; closing product issues `#4`–`#10` / `#12`–`#16` (Refs only)

## Drain order

1. Squash-merge FE heads (#398/#401/#404/#406/#412) independently when CLEAN; rebase peers after each merge.
2. Squash-merge VG #408/#413/#395 when Unit+IT CLEAN.
3. Rebase/fix #402 (DIRTY + Unit fail) and #403 before merge.
4. Continue UI/test residuals until only [human-external-gates.md](human-external-gates.md) remain.
