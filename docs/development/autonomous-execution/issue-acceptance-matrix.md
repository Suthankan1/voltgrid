# Issue acceptance matrix (honest)

Dated **2026-12-02 ~13:00 Asia/Colombo**. Tip `64293662`. Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

## VG milestones (#4–#10 closed — Refs only)

| Milestone | Software on main | Remaining |
| --- | --- | --- |
| VG-202 | Durable BFF tip `#382` + dual-context | `#416` live-WS revoke in flight; IdP MFA **HUMAN** |
| VG-204 | Equal-ts `#396`, liveness `#397` | `#413` TOCTOU; `#422` peer-dispatch (supersedes `#402`); `#418` fencing tip |
| VG-205 | Auth-token row_version `#399` | `#408` connector row_version; `#395` UNBOUNDED gap |

## Catalogue UI

| Band | Status |
| --- | --- |
| Driver | **LANDED**: DRV-01 `#407`, DRV-02 `#409`, DRV-05 `#414`, PAY-05 `#410`; **OPEN**: OIDC `#421` (replaces `#417`), DRV-03 list `#419` (`#420` closed) |
| Operator FE | **OPEN**: OPS-02 `#398`, FLT-01 `#401`, ADM-04 `#404`, ADM-03 `#406`, OPS-04 `#412` |
| DISABLED | Public SLA claims, map tiles, payment capture, partner/OCPI, V2G/PnC |

## Dead / replacement

| Closed | Replacement |
| --- | --- |
| #405 | #408 connector row_version |
| #411 | #413 TOCTOU on `fix/` |
| #417 | #421 OIDC sign-in |
| #420 | — DRV-03 stays on #419 |
| #402 | #422 dual-context peer-dispatch IT |
