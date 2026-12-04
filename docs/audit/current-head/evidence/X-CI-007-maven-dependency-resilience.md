# X-CI-007 Maven dependency resilience verification

Current baseline `87b9e945ca26503ac9eea9db30620f50c3681f0b` (Batch 004 / 06 tip). This refresh is evidence for [X-CI-007 #554](https://github.com/Suthankan1/voltgrid/issues/554). It credits [CI-005-MEMBERSHIP #516](https://github.com/Suthankan1/voltgrid/pull/516), Authorization Flow Maven bootstrap hardening, and the service CI Maven transport retries already present in workflow YAML.

## Controls in source

| Control | Where | Behavior |
| --- | --- | --- |
| Dependency/wrapper cache | Station, Authorization, Operations, Authorization Flow, CodeQL, Security Scanning | `actions/cache` keyed on wrapper/lock material before Maven runs |
| Transport retries | Same Maven workflows | `-Dmaven.wagon.http.retryHandler.count=3 -Daether.connector.http.retryCount=3` |
| Concurrency | Service unit/integration and CodeQL/Security Maven steps | `-T 1C` |
| Wrapper archive 429 | `integration-tests/oidc/run-membership-lifecycle.sh`, Authorization Flow bootstrap | Bounded retries with 10s/20s gaps for explicit Central archive HTTP 429 only |
| Non-masking | Same fixtures | Unrelated build failures, exhausted 429s, startup and browser failures propagate without retry |

Maven Resolver's bundled HTTP transport also retries 429/503 with a default count of three. Compilation, tests, and SBOM generation still run once after bootstrap.

## Local verification

On this baseline:

| Command | Result |
| --- | --- |
| `python3 integration-tests/oidc/test-membership-build-retry.py -v` | 6 passed, 0 failed (includes wrapper 429 retry, persistent 429 stop-before-startup, unrelated build failure without retry, membership failure without retry) |
| `python3 integration-tests/authorization-flow/test-bootstrap-maven.py -v` | 5 passed, 0 failed (wget/curl 429 retry classifiers, Java exhaustion with original status, non-retry failures, dual-wrapper warm success) |

Structured inspection of the six Maven-using workflows confirmed the retry flags, `-T 1C` where applicable, and cache steps. No workflow or fixture change was required for this reconciliation.

## Hosted evidence

- [#516 membership release](https://github.com/Suthankan1/voltgrid/actions/runs/46967021667) verified the bounded wrapper-429 path and successful membership after image build.
- Exhausted archive 429 attempts still fail the release aggregate ([47035455434](https://github.com/Suthankan1/voltgrid/actions/runs/47035455434)).

## Limits

Live Maven Central throttling is not reproduced on every candidate. Container registry errors and npm timeouts remain separate failure modes. Owner ruleset/check adoption remains B-GOV.
