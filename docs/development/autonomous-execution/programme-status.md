# Autonomous execution — historical programme status

> This snapshot records the programme at the time below. It is historical and is not the live execution state. For reconciliation and planning, see the [live completion tracker](../completion/README.md), [recovery audit](../../audit/current-head/README.md), and [refined backlog](../../audit/current-head/11-refined-microtask-backlog.md). Verify the live [main branch](https://github.com/Suthankan1/voltgrid/tree/main) and PR status before resuming work. The audit records its own baseline SHA.

Dated **2026-12-02 ~13:00 Asia/Colombo**. Refs [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (keep open). Gates **DISABLED**.

| Field | Value |
| --- | --- |
| Observed `origin/main` at snapshot | `642936624a70af021a6ed0de82252af1ae819444` (`64293662`) |
| Tip subject | `docs(autonomous-execution): acceptance ledger at tip 904cf084 (#415)` |
| PR activity at snapshot | Work in flight — see the [historical execution checkpoint](execution-checkpoint.md) |
| #64 state | **OPEN** |

## Recent tip chain (squash-merged)

| SHA | Subject |
| --- | --- |
| `64293662` | Acceptance ledger refresh (#415) |
| `64250c9e` | DRV-05 poll-only live session (#414) |
| `904cf084` | PAY-05 receipt download UX (#410) |
| `15a78aab` | DRV-02 discoverSites (#409) |
| `3ce153fa` | VG-204 liveness sequence (#397) |
| `34adced3` | DRV-01 PWA chrome (#407) |

## Honest posture

| Layer | Classification | Notes |
| --- | --- | --- |
| Catalogue | Foundation landed, acceptance pending | |
| GraphQL surfaces | Drained on main (fail-closed) | |
| Driver PWA | Chrome landing: DRV-01/02/05 + PAY-05; OIDC `#421` replaces `#417` | |
| DRV-03 | `#419` vehicle list only (`#420` closed) | |
| VG-204 peer dispatch | Prefer `#422` dual-context IT; `#402` closed superseded | |
| Commercial / partner / payment / hardware / V2G / PnC | Fail-closed DISABLED | |
| Freeze / VG-209 | Human-only OPEN | |
| #64 | Remains OPEN | |

Companion: [issue-acceptance-matrix.md](issue-acceptance-matrix.md), [execution-checkpoint.md](execution-checkpoint.md), [human-external-gates.md](human-external-gates.md).
