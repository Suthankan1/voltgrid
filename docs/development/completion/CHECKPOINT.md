# Execution checkpoint

Verified remote main: `f1b19e7c89e02d9713b2854071da541d352502c9` (#516).

Active task: AUD-NEW-012-DB under AUD-NEW-012. Branch: `feat/postgres-browser-session-storage`. Discover the PR and its current head with `gh pr view feat/postgres-browser-session-storage --json number,url,state,headRefOid,statusCheckRollup`.

AUD-NEW-013 and CI-005-MEMBERSHIP were owner-merged in [#515](https://github.com/Suthankan1/voltgrid/pull/515) and [#516](https://github.com/Suthankan1/voltgrid/pull/516). The checked candidate trees match their respective main merges. All applicable native post-merge workflows succeeded. See [the evidence index](EVIDENCE.md).

AUD-NEW-012-DB implements the shared PostgreSQL grant and envelope contract. The five PostgreSQL 18.6 tests exercise independent clients, including a blocked logout-envelope fetch that receives the rotated revision while the grant remains revoked. ADR 0018 records the topology and transaction contracts.

The owner requested a stop after pushing this task and opening its PR. Hosted checks remain to be verified on resume. The owner will restore the main ruleset separately. Do not merge without verified governance and applicable review.

After this delivery, AUD-NEW-012-RUNTIME covers app wiring and authenticated encryption on both BFFs. Provider rotation, outage, capacity and startup checks remain open under AUD-NEW-012. AUD-NEW-011 and authenticated driver journeys remain queued.

At interruption record active task, branch, PR, tested SHA, uncommitted paths, blockers and next safe command. At each merge verify main and record actual merge/check evidence. No new work while another task/PR is active.
