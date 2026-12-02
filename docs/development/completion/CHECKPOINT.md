# Execution checkpoint

Verified remote main: `79d9de21c176d9bfe75ad588ddcf75584a9937dc` (#515).

Active task: CI-005-MEMBERSHIP under VG-206. Branch: `ci/retry-membership-maven-bootstrap`. Active implementation PR: none.

CI-008, X-CI-006 and AUD-NEW-008 have verified evidence. AUD-NEW-007 remains blocked by the owner-paused ruleset. The existing release workflow was dispatched on current main in [run 46962865521](https://github.com/Suthankan1/voltgrid/actions/runs/46962865521). Two historical runs failed different Station simulator tests. See [the evidence index](EVIDENCE.md).

The repository owner merged AUD-NEW-013 in [#515](https://github.com/Suthankan1/voltgrid/pull/515). The PR head, checked merge candidate and resulting main tree are identical. The focused nine tests, full 801-test Station suite, 17 PR checks and five post-merge workflows passed. GitHub still reports no effective rules on main. See [evidence](EVIDENCE.md).

Release attempt 1 on `6409cf12` failed on a Maven Wrapper fetch and a Firefox deadline. The rerun passed both checks, then the membership job failed before assertions because Maven Central returned HTTP 429 during the Operations image build. The targeted retry fix passed five local command-fixture tests. The local real-stack test is running with `bash integration-tests/oidc/run-membership-lifecycle.sh`. Verify results and the hosted release candidate before counting this task as verified.

Next implementation after this repair is AUD-NEW-012 (shared sessions, with #512 partial work and the proposed PostgreSQL ADR on local branch `docs/bff-production-session-architecture`), followed by AUD-NEW-011 (remaining collection pagination and query plans, with #513 partial work). Authenticated driver journeys remain pending.

At interruption record active task, branch, PR, tested SHA, uncommitted paths, blockers and next safe command. At each merge verify main and record actual merge/check evidence. No new work while another task/PR is active.
