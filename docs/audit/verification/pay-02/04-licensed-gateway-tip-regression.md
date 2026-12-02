# PAY-02 — licensed gateway tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#26](https://github.com/Suthankan1/voltgrid/issues/26) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #26).

Original cells [01-…](01-licensed-gateway-foundation.md), [02-…](02-jpa-persistence.md), [03-…](03-licensed-gateway-graphql-surface.md). Re-verifies sandbox gateway intents (two options), signed sandbox callbacks, and **gates DISABLED** (`GatewayLiveMode.DISABLED`; `liveCaptureAuthorized=false`; no PAN/CVV). Sandbox only; no live payments.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f9bd59be5ce7e8dc4f86c1ff125ac493` (`#341`+`#343`+`#357` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema live gate | Flyway `V56` `live_capture_authorized=FALSE` CHECK | Migration tests |
| Live mode DISABLED | `LicensedGatewayService.LIVE_MODE` | Unit + GraphQL |
| Sandbox intents only | create/mark/callback mutations | GraphQL tests |
| No PAN/CVV | status `panCvvAccepted=false`; V56 comment | Static + GraphQL |
| Operator policy mirror | `gateway-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-pay-02-gateway-contract.py

cd services/station-service
./mvnw -Dtest=LicensedGatewayServiceTests,LicensedGatewayMigrationTests,LicensedGatewayGraphQlControllerTests,JpaLicensedGatewayStoreIntegrationTests test

cd apps/operator-web
node --test tests/gateway-policy.test.mjs
```

## Coordination

- Avoids open PRs and Worker A DRV-04 / INT-01 / frontend / OPS-02 lanes; Worker C FLT-01 / AUTH / DRV-10.

## Explicit non-claims

- Licensed Sri Lankan provider selection/approval
- Production credentials or live capture
- PCI PAN/CVV acceptance
- Closure of #26 / #64
