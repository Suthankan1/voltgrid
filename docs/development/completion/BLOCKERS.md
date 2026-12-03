# Blockers

| ID | Scope | Observation / next action |
|---|---|---|
| B-GOV | AUD-NEW-007 / #527 | On 2026-12-03 GitHub reported protected main with active ruleset 28591373, including PRs with resolved conversations, six strict status checks, and deletion and force-push protection. The owner must reconcile zero required approvals and the missing branch-name and release aggregate checks against the [CI-009 required-check plan](REQUIRED-CHECKS.md). |
| B-FORK | CI-010 / #535 | The least-privilege changes passed internal hosted verification. The owner must supply an authorized hosted fork PR with a dedicated fixture and evidence of secret isolation. Independent review remains outstanding. [Fork verification limits](../../audit/current-head/evidence/CI-010-workflow-trust-boundary.md) |
| B-CI | Release | PR #516 merged the membership build retry after all 37 release jobs passed. The separate Firefox setup deadline and Maven fetch history remain documented in [the evidence index](EVIDENCE.md). |
| B-SESSION | AUD-NEW-012 | PostgreSQL selected in ADR 0018. The database contract merged in #595 and its hosted checks passed. Both BFFs now use the shared runtime from #1121 with isolated Keycloak and PostgreSQL tests for rotation, revocation and outage recovery. Production deployment still requires owner approval, secret distribution, sizing, redundancy and an isolated restore drill. |
| B-DRV-JOURNEY | #30 / #896 | The continuous Driver simulator lifecycle and Driver complaint intake are merged. Parent #30 and the broader support task #896 remain open. Broader Driver and support gaps are listed in the [complaint evidence](../../audit/current-head/evidence/C-DRV01-06-driver-complaints.md). |
| B-EXTERNAL | VG-209 / affected features | See [human and external gates](../../programme/recovery-2026-12-02/13-human-and-external-gates.md) and [audit gate register](../../audit/current-head/15-human-external-gate-register.md). |

Record owner, affected IDs, evidence, next action and unblock criteria for new blockers. Refresh historical observations. Never fabricate legal, financial, hardware, human or security evidence. Keep activation fail-closed. A shared merge blocker does not automatically block independent local verification.
