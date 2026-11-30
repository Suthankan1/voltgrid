# Checkpoint — 2026-11-30

## Main

- **SHA**: `a43b2bde599030156a859d24019312ad00c05bf8`
- Merged through #109 (durable dispatch follow-up). Preserve #98–#104 and #107–#109.

## Open delivery

| PR | Scope | Status |
| --- | --- | --- |
| [#110](https://github.com/Suthankan1/voltgrid/pull/110) | VG-202 denied administrative audit on GraphQL + org-access production paths | Draft / CI in progress at last check |
| `remediation/vg-208-dispatch-claim-boundary` | VG-208 claim/expiry re-check before send; ambiguous send → `UNCERTAIN` | Local tests green; push next |

## Completed in this window

- Wired `AdministrativeAuditService.recordDeniedEvent` into GraphQL and organization-access denial paths (PR #110).
- Dispatch relay: `verifyBeforeSend` rechecks claim ownership, `REQUESTED` status and expiry; failed/false send is `UNCERTAIN`, not charger rejection.

## Still open (do not close)

- #4, #12–#16 Phase A remaining acceptance (browser/provider, multi-tenant mapping, signed-token inventory, device credential lifecycle, audit immutability/retention).
- #7 remaining GraphQL bounds, replay-after-restore application scenarios.
- #10 simulator/hardware + remaining dispatch races (session generation fencing, crash between command/dispatch updates, concurrent relay across processes).
- #5/#6/#8/#9 and commercial phases per #64.

## Exact next actions

1. Push and open draft PR for dispatch-claim-boundary; comment on #10.
2. Confirm #110 final-head CI; leave draft until owner merge.
3. Resume Phase A from #12/#16 remaining criteria using issue bodies, not a full re-audit.
