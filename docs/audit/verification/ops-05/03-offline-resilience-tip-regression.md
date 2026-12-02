# OPS-05 — offline resilience tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#34](https://github.com/Suthankan1/voltgrid/issues/34) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #34).

Original cells [01-…](01-offline-resilience-foundation.md) and [02-…](02-offline-resilience-graphql-surface.md). Re-verifies charger-vs-PWA split, fail-closed offline start/dispatch, PENDING→uncertain billing posture, no-op reconciliation port, and **gates DISABLED** (`ChargerOfflineCapabilityMode` / `LiveHardwareDispatchMode`). No fabricated settlement.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d5533267271fe6bfb47681f09183780e2cef5b` (`#335`+`#348` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Charger offline capability DISABLED | `OfflineResiliencePolicyService.CHARGER_OFFLINE_CAPABILITY_MODE` | Policy + GraphQL tests |
| Live hardware dispatch DISABLED | `LIVE_HARDWARE_DISPATCH_MODE` | Policy + GraphQL tests |
| Universal offline start / remote-while-offline false | `mayOfferUniversalOfflineStart` / `mayDispatch…` | Status view + GraphQL |
| PENDING disconnect uncertain; session → queue candidate | `dispositionForDisconnect` | Policy + GraphQL disposition |
| No invented settlement | `NoOpOfflineResilienceReconciliationPort` | Static gate |
| Driver shell gates stay false | `driver-feature-gates` + connectivity policy | Static gate |

## Automated evidence

```bash
python3 tests/infrastructure/verify-ops-05-offline-resilience-contract.py

cd services/station-service
./mvnw -Dtest=OfflineResiliencePolicyServiceTests,OfflineResilienceReconciliationHookTests,OfflineResilienceGraphQlControllerTests test

cd apps/driver-web
node --test tests/connectivity-resilience-policy.test.mjs
```

## Coordination

- Avoids open PRs `#308`, `#315`–`#316`, `#319`, `#321`–`#322`, `#324`, `#326`–`#327`, `#334`–`#335`, `#337`–`#341`.
- Avoids Worker A frontend / late-Accepted and Worker C AUTH-01 ownership.

## Explicit non-claims

- Hardware local-list / offline start on supported chargers
- Automated PAY-06 billing on reconnect
- Closure of #34 / #64
