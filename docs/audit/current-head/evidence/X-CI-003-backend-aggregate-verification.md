# X-CI-003 backend aggregate verification

Current baseline `0a882e71103b34025b222357436b3c34d0a81641` (Batch 004 / 02 tip). This refresh is evidence for [X-CI-003 #550](https://github.com/Suthankan1/voltgrid/issues/550). It credits the release graph documented by [CI-008 #534](https://github.com/Suthankan1/voltgrid/issues/534) / [PR #1138](https://github.com/Suthankan1/voltgrid/pull/1138) and the full-mode hosted artifact from that work.

## Release backend aggregate

[Release candidate verification](../../../../.github/workflows/release-candidate.yml) already builds and tests the three backend services plus the cross-service authorization flow whenever scope is `full`:

| Release job | Reusable workflow | Backend coverage |
| --- | --- | --- |
| `authorization` | `authorization-service-ci.yml` | Authorization Service unit and integration |
| `station` | `station-service-ci.yml` | Station Service unit plus four integration shards |
| `operations` | `operations-service.yml` | Operations Service unit plus two integration shards |
| `authorization-flow` | `authorization-flow-e2e.yml` | Temporary PostgreSQL, child-service startup, Station→Authorization boundary |

The [result verifier](../../../../.github/scripts/verify-release-result.jq) requires those four suite keys to succeed in full mode and to be explicitly skipped in documentation mode. Path filters on the native workflows therefore cannot omit backend evidence from a full release candidate. No new coordinator job was required; the release aggregate already enforces complete backend evidence for an immutable SHA.

## Exact SHA evidence

| Evidence | SHA | Backend outcome |
| --- | --- | --- |
| [Full release run 47060102340](https://github.com/Suthankan1/voltgrid/actions/runs/47060102340) artifact `release-verification-66c2aa9315a040bc1afb63c2103519b0782cb406` | `66c2aa9315a040bc1afb63c2103519b0782cb406` | `authorization`, `station`, `operations`, and `authorization-flow` all `success` |
| Same run test-count artifacts | Same SHA | Authorization 66 passed; Operations 84 unit + 118 integration = 202 passed; Station 505 unit + 310 integration = 815 passed; Authorization Flow 4 passed (1087 backend tests, 0 failed/skipped in those artifacts) |
| Native main push backend runs | `7a23810120ff680016df159f97a65396c5fd6382` | [Station 47161049078](https://github.com/Suthankan1/voltgrid/actions/runs/47161049078), [Authorization 47161049235](https://github.com/Suthankan1/voltgrid/actions/runs/47161049235), [Operations 47161049600](https://github.com/Suthankan1/voltgrid/actions/runs/47161049600), [Authorization Flow 47161049197](https://github.com/Suthankan1/voltgrid/actions/runs/47161049197) all succeeded |

`git diff --name-only 7a23810120ff…0a882e71103b -- services/ contracts/authorization integration-tests/authorization-flow/` is empty, so the current Batch 004 / 02 tip shares the backend service and authorization-flow trees with that successful main push. Relative to the CI-008 full candidate merge `8de670e629fb…`, the same paths are also unchanged; later workflow edits only retag Action pins, artifact names, retention, and browser-diagnostic fixture wiring.

Replaying the downloaded `verification.json` through `jq -e -f .github/scripts/verify-release-result.jq` succeeded on this tree. `python3 tests/infrastructure/test-release-gate.py -v` passed 8/8.

## Limits and disposition

Hardware, commercial activation, production restore, and owner ruleset addition of a separately named "backend aggregate" required check remain outside this task. Documentation-mode PRs intentionally skip the four backend suites while still requiring CodeQL and security. This task needed evidence reconciliation only.
