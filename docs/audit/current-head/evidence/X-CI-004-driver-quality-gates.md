# X-CI-004 Driver Web quality gate verification

Current baseline `7ab08ee8eed4d3f5aa45c273537cd8c963344b21` (Batch 004 / 03 tip). This refresh is evidence for [X-CI-004 #551](https://github.com/Suthankan1/voltgrid/issues/551). It credits [CI-007 #533](https://github.com/Suthankan1/voltgrid/issues/533) / [PR #1137](https://github.com/Suthankan1/voltgrid/pull/1137), [AUD-NEW-004 #542](https://github.com/Suthankan1/voltgrid/issues/542) / [PR #507](https://github.com/Suthankan1/voltgrid/pull/507) / [PR #1151](https://github.com/Suthankan1/voltgrid/pull/1151), and the [CI-007 evidence](CI-007-driver-quality-verification.md).

## Pipeline jobs

[Driver Web CI](../../../../.github/workflows/driver-web-ci.yml) still reports the required quality gates in a single `test` job:

| Required work | Workflow step / package script |
| --- | --- |
| Frozen install | Node 26, pnpm 12.4.2, lockfile-keyed cache, `pnpm install --frozen-lockfile --prefer-offline` |
| Unit tests | `pnpm test` |
| Lint | `pnpm lint` |
| TypeScript | `pnpm typecheck` |
| Production build | `pnpm build` |
| E2E and accessibility | Chromium install then `pnpm test:e2e` (desktop 1280×800 and mobile 320×640, including axe) |
| Production dependency audit | `pnpm audit --prod` when called from the release candidate |

[Release candidate verification](../../../../.github/workflows/release-candidate.yml) reuses this workflow as the `driver` suite in full mode. The `identity` job supplies authenticated Driver journey coverage; anonymous Playwright intentionally has no OIDC fixture.

## Local verification on this baseline

From `apps/driver-web` on `7ab08ee8…`:

| Command | Result |
| --- | --- |
| `pnpm install --frozen-lockfile` | Succeeded |
| `pnpm test` | 130 passed, 0 failed, 0 skipped |
| `pnpm lint` | 0 errors, 1 existing unused-variable warning |
| `pnpm typecheck` | Succeeded |
| `pnpm build` | Next.js production build succeeded |
| `pnpm test:e2e` | 6 passed (3 desktop + 3 mobile), including axe scans |
| `pnpm audit --prod` | No known vulnerabilities |

Also passed: `python3 integration-tests/oidc/test-membership-build-retry.py` and `python3 tests/infrastructure/test-release-gate.py -v` (8/8).

## Hosted evidence

- [CI-007 / #1130 full release Driver job](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340/job/144093243416) on `66c2aa9315a040bc1afb63c2103519b0782cb406`: frozen install, 130 unit tests, lint, typecheck, build, six anonymous Chromium cases, and production audit.
- Same release [identity job](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340/job/144095310453): authenticated Driver journeys.
- Batch 003 AUD-NEW-004 re-verification on `d94570789c6b0b8c00cd5d4765210b2308277f5e` confirmed the same workflow job set and local 130/6 results.

No Driver application, workflow, or package-script changes were required for this reconciliation.

## Limits

Anonymous browser coverage is not authenticated acceptance. Authenticated coverage remains release `identity` / `browser-sessions`. Simulator charging and disabled payment capture stay non-production. Wider Driver product acceptance remains under [#30](https://github.com/Suthankan1/voltgrid/issues/30).
