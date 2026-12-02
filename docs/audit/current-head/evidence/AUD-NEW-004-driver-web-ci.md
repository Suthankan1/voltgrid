# AUD-NEW-004 — Driver Web CI quality gates (evidence)

**Task:** AUD-NEW-004  
**Finding:** F-CI-004 / CI-007  
**Base SHA:** `0a74f90aa204e8e5a548bc159edb2931ea358420`  
**Branch:** `fix/aud-new-004-driver-web-ci`  
**Author identity:** Suthankan

## Problem

Driver Web CI previously ran only `pnpm test`. Package scripts lacked lint and typecheck; CI never verified a production build.

## Change

- `apps/driver-web/package.json`: add `lint`, `typecheck`; add `eslint` + `eslint-config-next@16.4.6`.
- `apps/driver-web/eslint.config.mjs`: Next core-web-vitals + TypeScript config (aligned with Operator Web).
- `apps/driver-web/pnpm-lock.yaml`: lockfile update for eslint packages.
- `.github/workflows/driver-web-ci.yml`: after frozen install run unit tests, lint, typecheck, and production build; timeout 15 minutes.

## Local verification (before PR)

| Command | Result |
|---|---|
| `pnpm test` | 106 passed |
| `pnpm lint` | pass (1 pre-existing unused-var warning) |
| `pnpm typecheck` | pass |
| `pnpm build` | pass |

## Residual (not this task)

Playwright E2E / accessibility / responsive browser suites are not present under `apps/driver-web` yet. Add them as a follow-up microtask once a driver auth/browser fixture exists (do not claim those gates here).

**CI retrigger:** 2026-12-02T16:30:00Z
