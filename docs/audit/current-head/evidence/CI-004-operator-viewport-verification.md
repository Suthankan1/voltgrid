# CI-004 Operator Web viewport verification

Verified baseline `878303321aac6234aed98ec5601670f69f441c60`. The original [#478 fix](https://github.com/Suthankan1/voltgrid/pull/478) addressed the Playwright failure where visible sidebar controls were outside the actionable viewport. The [historical evidence](AUD-NEW-006-operator-sidebar-viewport.md) remains the implementation record. This verification covers [CI-004 #531](https://github.com/Suthankan1/voltgrid/issues/531).

## Source reconciliation

The [sidebar](../../../../apps/operator-web/src/components/shell/sidebar.tsx) still limits desktop height to `dvh`, keeps the collapse control above the navigation, and gives the navigation section its own vertical scrolling area. The sidebar, shared shell, mobile drawer, global stylesheet, Playwright configuration, and four focused browser specs are unchanged from historical verification SHA `6409cf12040ecba222cb69545b03cc07f2cad4ba`.

The [Operator layout](../../../../apps/operator-web/src/app/%28operator%29/layout.tsx) now redirects unauthenticated users through a validated return path. The organization selector now handles missing membership data, and the route helper has an allowlist for authenticated return destinations. Those changes warranted rechecking the production shell with authenticated navigation. The Operator source and lockfile, shared auth, native Operator workflow, and local OIDC fixture match main merge `8de670e629fb6556a9f3e9c7b55a6d7f97ab71c3`, whose tested merge candidate `66c2aa9315a040bc1afb63c2103519b0782cb406` has the same tree as that merge.

## Coverage

| Requirement | Checked behavior and source |
| --- | --- |
| Desktop navigation and sidebar toggle | [Shell spec](../../../../apps/operator-web/e2e/shell.spec.ts) checks approved hierarchy, active states, collapse and expansion. The [shell unit suite](../../../../apps/operator-web/tests/shell.test.mjs) checks the viewport bounds and the order of the toggle and scroll region. |
| Narrow and mobile layouts | The shell and [responsive matrix](../../../../apps/operator-web/e2e/cross-browser.spec.ts) verify compact and expanded rails, mobile drawer access, accessible labels and horizontal overflow across eight matrix viewports. Mobile shell cases include 320×568 and 390×844. |
| Keyboard, focus and scrolling | The shell spec checks mobile scroll lock, focus trap, Escape and focus restoration. The [Operator spec](../../../../apps/operator-web/e2e/operator.spec.ts) tabs to the skip link, activates it and verifies main receives focus. |
| Diagnostics, attention, Help and Operations | The [attention/Diagnostics/Help spec](../../../../apps/operator-web/e2e/attention-diagnostics-help.spec.ts) exercises lower navigation links, all six destinations, responsive behavior and keyboard disclosure. The Operator spec covers the Operations navigation, cursors and error state. |
| Browser coverage | [Playwright config](../../../../apps/operator-web/playwright.config.ts) runs the attention-specific spec in Chromium. The Operator, shell and cross-browser specs run in Chromium, Firefox and WebKit. |

## Hosted verification on equivalent source

All nine Operator jobs succeeded in [release run 47060102340](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340). The [static job](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340/job/144093243393) passed 471 unit tests, lint and typecheck. The [production build](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340/job/144093243525) passed. Chromium reported [2](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340/job/144093628920), [23](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340/job/144093628996) and [27](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340/job/144093629043) passing cases in the shards and [one](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340/job/144093629065) in the separate session-lifecycle job. [Firefox](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340/job/144093629119) and [WebKit](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340/job/144093629111) each passed 18. The docs-only CI-004 delivery scope intentionally skips application suites.

## Local verification on the current baseline

The frozen lockfile install, production build and TypeScript check passed. Lint reported zero errors and six warnings. The unit suite passed all 471 tests, including the shell constraints. The first unit run hit the terminal sandbox's local-listen restriction in the Next startup fixture. The complete suite passed when rerun with local listen permission.

With the existing loopback Keycloak fixture and Playwright 1.63.0, the focused run was:

```sh
pnpm exec playwright test e2e/shell.spec.ts e2e/operator.spec.ts e2e/attention-diagnostics-help.spec.ts e2e/cross-browser.spec.ts --reporter=line
```

All 19 Chromium and 18 WebKit cases passed on macOS. Firefox produced 18 setup failures before navigating to the app. Its Playwright executable started but could not find the temporary profile folder. A standalone launch with a fresh temporary directory reproduced the same error. Firefox coverage therefore relies on the hosted Firefox evidence above and the [exact-baseline Operator workflow dispatch](https://github.com/Suthankan1/voltgrid/actions/runs/47076531187). No application source, test assertions, browser configuration, or test timeout was changed to obtain these results.
