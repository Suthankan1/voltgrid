# DRV-09 — waitlist/queue ETA tip regression (guaranteed start DISABLED live)

Dated 2026-12-02 (Asia/Colombo). Refs [#56](https://github.com/Suthankan1/voltgrid/issues/56) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #56).

Original cells [01-…](01-waitlist-eta-foundation.md), [02-…](02-jpa-waitlist-store.md), [03-…](03-waitlist-graphql-surface.md). Re-verifies opt-in waitlist + uncertain ETA on tip with **gates DISABLED**: `GuaranteedStartTimeMode.DISABLED`, `guaranteedStartEnabled=false`, `guaranteedStartClaimed=false`, `etaAlwaysUncertain=true`. `CommercialActivationGate` unwired. Distinct from DRV-08 reservations and PAY-04 wallet (Worker B).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `d3c11be8bb934d2fa8637d1d7f035dd0f9a504ff` (`d3c11be8` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Guaranteed start hard-DISABLED | `WaitlistService.GUARANTEED_START_MODE` | Unit + static gate |
| Status gate | `WaitlistStatusGateView.current` → enabled=false, etaAlwaysUncertain=true | Static gate |
| Entry claims | `guaranteedStartClaimed` always false | GraphQL tests |
| Driver policy | `mayClaimGuaranteedStartTime() === false` | Node test |
| Distinct from reservations | Separate Flyway/service surface | Static gate |

## Automated evidence

```bash
python3 tests/infrastructure/verify-drv-09-waitlist-contract.py

cd services/station-service
./mvnw -Dtest=WaitlistServiceTests,WaitlistGraphQlControllerTests,WaitlistMigrationTests test

cd apps/driver-web
node --test tests/waitlist-policy.test.mjs
```

## Coordination

- Catalogue DRV-09 is waitlist/queue ETA (not payment methods); live start promise stays DISABLED.
- Skips PAY-04 (Worker B) and AUTH-02 (Worker C).
- Avoids open residual PRs including `#370` HOST-02 and Worker B/C lanes.

## Explicit non-claims

- Guaranteed / live start-time promises
- Payment-method wallet capture (PAY-04 — out of scope)
- Closure of #56 / #64
- `CommercialActivationGate` (remains unwired; gates DISABLED)
