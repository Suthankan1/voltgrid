# AUD-NEW-006 — Operator Web sidebar viewport (evidence)

**Task:** AUD-NEW-006  
**Finding:** F-CI-001  
**Base SHA:** `b941c5672b5f8676831fbd3d4b062a3eb7e6bf5a`  
**Branch:** `fix/aud-new-006-operator-sidebar-viewport`  
**Author identity:** Suthankan

## Problem

Historical Operator Web CI failures (e.g. runs 46875596714 / 46875552210) timed out clicking:

- `Collapse sidebar`
- `Diagnostics` navigation

Playwright reported the controls visible/enabled but **outside of the viewport**. The Workspace/Support nav grew large enough that a bottom-of-sidebar collapse control and lower nav destinations were no longer reliably clickable.

## Change

`apps/operator-web/src/components/shell/sidebar.tsx`:

- Constrain the aside with `md:h-dvh md:max-h-dvh md:overflow-hidden`.
- Keep primary navigation in a `flex-1 min-h-0 overflow-y-auto overscroll-contain` region.
- Move the collapse/expand control into the non-scrolling header so it remains inside the viewport.

`apps/operator-web/tests/shell.test.mjs`:

- Assert height constraints and that the collapse control appears above Primary navigation.

## Local verification (before PR)

| Command | Result |
|---|---|
| `pnpm test` | 449 passed |
| `pnpm exec tsc --noEmit` | pass |
| `pnpm lint` | pass (pre-existing unused-var warnings only) |
| `pnpm build` | pass |
| `pnpm exec playwright test --project=chromium e2e/shell.spec.ts e2e/operator.spec.ts e2e/attention-diagnostics-help.spec.ts` | **18 passed** |

## Acceptance

- No `force: true` clicks and no timeout-only mitigations.
- Collapse control remains inside the first viewport of the sidebar.
- Lower destinations (Diagnostics/Help) remain reachable via the scrollable nav region; focused e2e covering the historical failures passed locally.
