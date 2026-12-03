# Blockers

| ID | Scope | Observation / next action |
|---|---|---|
| B-GOV | AUD-NEW-007 | On 2026-12-03 GitHub reported `main.protected=false`, no effective rules, and no legacy branch protection. The owner must restore enforcement on [ruleset 28591373](https://github.com/Suthankan1/voltgrid/rules/28591373) and confirm the required check set before merges resume. The disabled ruleset has six CodeQL/security contexts. It omits branch naming and full release verification. Follow the [CI-009 required-check plan](REQUIRED-CHECKS.md) for the exact contexts and review settings. Confirm effective PR, status and conversation requirements through the branch-rules API after activation. |
| B-CI | Release | PR #516 merged the membership build retry after all 37 release jobs passed. The separate Firefox setup deadline and Maven fetch history remain documented in [the evidence index](EVIDENCE.md). |
| B-SESSION | AUD-NEW-012 | PostgreSQL selected in ADR 0018. The database contract merged in #595 and its hosted checks passed. Both BFFs now use the shared runtime from #1121 with isolated Keycloak and PostgreSQL tests for rotation, revocation and outage recovery. Production deployment still requires owner approval, secret distribution, sizing, redundancy and an isolated restore drill. |
| B-DRV-JOURNEY | #30 / #896 | The continuous Driver simulator lifecycle and Driver complaint intake are merged. Parent #30 and the broader support task #896 remain open. Broader Driver and support gaps are listed in the [complaint evidence](../../audit/current-head/evidence/C-DRV01-06-driver-complaints.md). |
| B-EXTERNAL | VG-209 / affected features | See [human and external gates](../../programme/recovery-2026-12-02/13-human-and-external-gates.md) and [audit gate register](../../audit/current-head/15-human-external-gate-register.md). |

Record owner, affected IDs, evidence, next action and unblock criteria for new blockers. Refresh historical observations. Never fabricate legal, financial, hardware, human or security evidence. Keep activation fail-closed. A shared merge blocker does not automatically block independent local verification.
