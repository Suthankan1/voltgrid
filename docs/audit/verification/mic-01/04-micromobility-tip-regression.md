# MIC-01 — micromobility tip regression (battery swap DISABLED)

Dated 2026-12-02 (Asia/Colombo). Refs [#59](https://github.com/Suthankan1/voltgrid/issues/59) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #59).

Original cells [01-…](01-micromobility-foundation.md), [02-…](02-jpa-micromobility-store.md), [03-…](03-micromobility-graphql-surface.md). Re-verifies two-/three-wheeler profiles + EVSE capabilities on tip with **gates DISABLED**: `BatterySwapMode.DISABLED`, no passenger-car assumptions, durable `JpaMicromobilityStore`, GraphQL `micromobilityStatus` reports swap off. `CommercialActivationGate` unwired.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `07751620e1dd3ac81eeb2e15bccb719a89954b0c` (`07751620` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Swap hard-DISABLED | `MicromobilityService.BATTERY_SWAP_MODE` | Unit + static gate |
| Durable store | `JpaMicromobilityStore` | Integration tests |
| GraphQL status | `micromobilityStatus` → `batterySwapMode` | Controller + static |
| Driver policy | `mayActivateBatterySwap` false | Node test |
| Classes only | TWO_WHEELER / THREE_WHEELER | Policy + service |

## Automated evidence

```bash
python3 tests/infrastructure/verify-mic-01-micromobility-contract.py

cd services/station-service
./mvnw -Dtest=MicromobilityServiceTests,JpaMicromobilityStoreIntegrationTests,MicromobilityGraphQlControllerTests,MicromobilityMigrationTests test

cd apps/driver-web
node --test tests/micromobility-policy.test.mjs
```

## Coordination

- Follows open `#389` DRV-02; avoids Worker B/C lanes (ENR-03 / INT-04) and other open residuals.

## Explicit non-claims

- Battery swap operations / authorized hardware
- Closure of #59 / #64
- `CommercialActivationGate` (remains unwired; gates DISABLED)
