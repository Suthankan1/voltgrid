# Blockers

| ID | Scope | Observation / next action |
|---|---|---|
| B-GOV | AUD-NEW-007 | GitHub reports `main.protected=false`, no effective rules, and no legacy branch protection. The owner must restore enforcement on [ruleset 28591373](https://github.com/Suthankan1/voltgrid/rules/28591373) and confirm the required check set before merges resume. The disabled ruleset has six CodeQL/security contexts. It omits branch naming and full release verification. Use checks that report on every eligible PR when adding required contexts, since service workflows use path filters. Confirm effective PR, status and conversation requirements through the branch-rules API after activation. |
| B-CI | CI-005-MEMBERSHIP / release | Latest full run on `6409cf12` passed Station CI. Its retry passed the Maven-dependent Authorization Flow and Firefox checks, then failed to build the Operations image for the membership job on a Maven Central HTTP 429. Verify the scoped build retry before counting current full-release verification. See [the evidence index](EVIDENCE.md). |
| B-SESSION | AUD-NEW-012 | Shared topology decision and multi-process tests; #512 is partial. |
| B-EXTERNAL | VG-209 / affected features | See [human and external gates](../../programme/recovery-2026-12-02/13-human-and-external-gates.md) and [audit gate register](../../audit/current-head/15-human-external-gate-register.md). |

Record owner, affected IDs, evidence, next action and unblock criteria for new blockers. Refresh historical observations. Never fabricate legal, financial, hardware, human or security evidence. Keep activation fail-closed. A shared merge blocker does not automatically block independent local verification.
