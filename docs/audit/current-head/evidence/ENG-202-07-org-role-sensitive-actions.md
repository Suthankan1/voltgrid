# ENG-202-07 — Current organization role on sensitive actions

| Field | Value |
| --- | --- |
| Task | `ENG-202-07` / #584 |
| Parent | #4 |
| Tested SHA | `9c1661471421ffbb20b038b8ae6c322ce65d912a` (signed) |
| Candidate base | `d735ffdaa0e5892a85a9c727fc23af34b009e0b1` |
| Credit | `resolveActiveSession` / `authorizeMutation` → `organizationAccess`; prior R.3E membership denial matrix |

## Acceptance mapping

| Criterion | Implementation | Evidence |
| --- | --- | --- |
| Role downgrade without waiting for JWT expiry | `resolveActiveSession` re-calls Station membership and returns `roles: [access.role]` even when the stored session blob still holds the prior role | New `R.3E active session reflects role downgrade and clears on membership revocation` (OWNER → SUPPORT while `sessions.get(id).user.roles` remains SUPPORT) |
| Membership revocation without waiting for JWT expiry | Denied membership (`organizationAccess` null) → `invalidateMembershipSession` deletes the handle; subsequent resolve is anonymous | Same case (403 → session undefined); existing `R.3E admin mutations…` (`revoked membership` / unavailable / expired) |
| Sensitive actions re-check current membership | `authorizeMutation` calls `organizationAccess` before returning bearer headers; GraphQL mutations never fire when membership is denied | `R.3E admin mutations require same-origin requests and current membership` |
| Trace to source | `apps/operator-web/src/lib/auth.ts` `resolveActiveSession`, `authorizeMutation`, `organizationAccess` | Inspected on base `d735ffda`; regression added in this tip |

## Commands

```sh
# From apps/operator-web
pnpm exec node --test tests/oidc-provider.test.mjs
# → 68 pass / 0 fail / 0 skip
```

Artifact: `/opt/cursor/artifacts/eng-202-07-oidc.log`

## Changes in this delivery

- `apps/operator-web/tests/oidc-provider.test.mjs` — configurable membership role fixture; explicit role-downgrade + revocation session-clear case
- Evidence document

## Limitations

- Full cross-service Keycloak membership lifecycle (`integration-tests/oidc/run-membership-lifecycle.sh`) not re-run in this slice; BFF path is covered in-process against the Station organization fixture.
- Role→permission matrix across every GraphQL/API operation is ENG-202-08 / #585.
- Tracker ledger deferred (exclusive writer).
