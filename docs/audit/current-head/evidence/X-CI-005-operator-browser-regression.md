# X-CI-005 Operator browser regression verification

Current baseline `907e9688dd734c2027767741f86fca800010caeb` (Batch 004 / 04 tip). This refresh is evidence for [X-CI-005 #552](https://github.com/Suthankan1/voltgrid/issues/552). It credits [CI-004 #531](https://github.com/Suthankan1/voltgrid/issues/531) / [PR #1135](https://github.com/Suthankan1/voltgrid/pull/1135), [AUD-NEW-006 #544](https://github.com/Suthankan1/voltgrid/issues/544) / [PR #478](https://github.com/Suthankan1/voltgrid/pull/478) / [PR #1154](https://github.com/Suthankan1/voltgrid/pull/1154), and the [AUD-NEW-006 evidence](AUD-NEW-006-operator-sidebar-viewport.md).

## Coverage

[Operator Playwright config](../../../../apps/operator-web/playwright.config.ts) runs `e2e/operator.spec.ts`, `e2e/shell.spec.ts`, and `e2e/cross-browser.spec.ts` in Chromium, Firefox, and WebKit against the local Keycloak fixture and GraphQL fixture. The shell keeps the collapse control above a separately scrollable navigation region (`md:h-dvh md:max-h-dvh md:overflow-hidden` with `min-h-0 overflow-y-auto` nav). The cross-browser matrix covers eight viewports from 320×568 through 1920×1080.

## Local verification on this baseline

From `apps/operator-web` with the existing `workspace-identity-provider-1` Keycloak fixture:

| Command | Result |
| --- | --- |
| `pnpm install --frozen-lockfile` | Succeeded |
| `pnpm test` | 471 passed, 0 failed |
| `pnpm build` | Next.js production build succeeded |
| `pnpm test:e2e:cross-browser` | 54 passed (18 Chromium + 18 Firefox + 18 WebKit), 0 failed |

No Operator layout, Playwright, or workflow changes were required. No viewport click uses `force: true` in these suites.

## Hosted evidence

- Batch 003 AUD-NEW-006 on `02faf72979f5255cbb2d283c920ebdfd1f482962`: Chromium 18, Firefox 18, WebKit 17 with one WebKit internal navigation error that passed on immediate rerun; documentation release [47193754409](https://github.com/Suthankan1/voltgrid/actions/runs/47193754409).
- CI-004 / full release Operator jobs on `66c2aa9315a040bc1afb63c2103519b0782cb406` in [run 47060102340](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340): Firefox and WebKit each passed 18 cases alongside Chromium shards.

## Limits

Live Operator acceptance against real Station/Operations APIs remains outside this fixture path. Hardware commands and commercial activation stay disabled. Owner ruleset enforcement remains B-GOV.
