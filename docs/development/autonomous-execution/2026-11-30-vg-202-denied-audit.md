# Checkpoint — 2026-11-30 · Denied-action audit production paths

- **Main base**: `a43b2bde599030156a859d24019312ad00c05bf8`
- **Branch**: `remediation/vg-202-denied-audit-production`
- **Issues**: #4, #16 (partial). #12–#15 unchanged by this slice.
- **Open PRs before start**: none.

## Completed in this slice

Production GraphQL and organization-access HTTP paths now call `recordDeniedEvent`. Denied rows use `REQUIRES_NEW` so they survive outer rollback. Local evidence: 18 focused tests, 0 failures.

## Still open

- #16 runtime DB role separation, retention/#18 integration, full denied-action inventory across Operations.
- #4 / #12–#15 remaining acceptance.
- #10 simulator/hardware.
- Owner merge of this PR.

## Exact next action

After this PR is pushed: create draft PR, update #16/#4/#64 comments, then continue the next eligible Phase A gap (Operations denied-audit inventory or VG-208 dispatch-boundary concurrency) without waiting for merge.
