# Historical execution checkpoint — continuous software drain

> This snapshot preserves the PR queue and decisions recorded at the time below. It is historical and is not the live execution state. For reconciliation and task selection, see the [live completion tracker](../completion/README.md), [recovery audit](../../audit/current-head/README.md), and [refined backlog](../../audit/current-head/11-refined-microtask-backlog.md). Check current PR states and CI on [GitHub](https://github.com/Suthankan1/voltgrid/pulls) before acting on any entry.

Dated **2026-12-02 ~13:00 Asia/Colombo**.

| Field | Value |
| --- | --- |
| Observed `origin/main` at snapshot | `642936624a70af021a6ed0de82252af1ae819444` |
| #64 | **OPEN** |
| Merge Lead CLEAN | FE `test` + docs_core; Java Unit+IT |

## Landed recently

#396 #399 #407 #397 #409 #410 #414 #415

## PR queue at the time of the snapshot

| PR | Tip | Notes |
| --- | --- | --- |
| #419 | `7f6759ba` | DRV-03 vehicle list |
| #421 | — | OIDC replaces #417 |
| #422 | `fc153b78` | VG-204 peer-dispatch IT (prefer; #402 closed) |
| #398/#401/#404/#406/#412 | FE | CI warming |
| #408/#413/#395/#416/#418 | Foundation | Unit+IT |
| #403 | DRV-04 SIMULATOR | Unit+IT failing — fix |

## Constraints recorded at the time

No freeze signatures; keep #64 open; do not merge dead #402/#417/#420.
