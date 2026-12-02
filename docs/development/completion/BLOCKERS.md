# Blockers

| ID | Scope | Observation / next action |
|---|---|---|
| B-GOV | AUD-NEW-007 | Baseline main unprotected; owner/admin approval and configuration required. |
| B-CI | CI-008 / release | Hosted CI absent at prior 5277fe04 snapshot; refresh current runs. #509/#510 workflow additions do not establish hosted success. |
| B-SESSION | AUD-NEW-012 | Shared topology decision and multi-process tests; #512 is partial. |
| B-EXTERNAL | VG-209 / affected features | See [human and external gates](../../programme/recovery-2026-12-02/13-human-and-external-gates.md) and [audit gate register](../../audit/current-head/15-human-external-gate-register.md). |

Record owner, affected IDs, evidence, next action and unblock criteria for new blockers. Refresh historical observations. Never fabricate legal, financial, hardware, human or security evidence. Keep activation fail-closed. A shared merge blocker does not automatically block independent local verification.
