# AUD-NEW-002 / F-SEC-002 — Driver auth fail-closed

## Change

Private Driver Web GraphQL clients no longer read `STATION_GRAPHQL_AUTHORIZATION` or fall back to `DRIVER_ORGANIZATION_ID` for tenant context.

- `getAuthHeaders()` returns session-derived `Authorization` + `X-Tenant-Id` only.
- `*-api.ts` helpers accept explicit `authHeaders` and never inject env Bearer tokens.
- App pages resolve `organizationId` from `getSession().user.activeOrganizationId`.
- Server actions (`driver-command-actions`, session receipt download) pass `await getAuthHeaders()`.

## Local verification

- `pnpm test` — 110 passed (includes `aud-new-002-auth-fail-closed.test.mjs`)
- `pnpm lint` — pass (existing unused-var warning only)
- `pnpm typecheck` — pass
- `pnpm build` — pass

## Acceptance

- Env set without session does not attach Authorization on private fetches.
- Missing session org keeps private routes unconfigured/unavailable (fail closed).
- Session headers are forwarded when provided.
