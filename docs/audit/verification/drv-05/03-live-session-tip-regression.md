# DRV-05 — live session tip regression (Accepted≠charging / Observed)

Dated 2026-12-02 (Asia/Colombo). Refs [#32](https://github.com/Suthankan1/voltgrid/issues/32) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #32).

Original cells [01-…](01-live-session-foundation.md) and [02-…](02-live-session-graphql-surface.md). Re-verifies poll-only live session projection on tip with **gates DISABLED**: `LiveSessionPaymentDisplayMode.DISABLED`, no fabricated energy, and explicit **Accepted≠charging** / **Observed≠payment** presentation policy (OCPP Accepted or FRESH/observed labels never unlock charging/payment success UI). `CommercialActivationGate` unwired.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `4bd9e31067271fe6bfb47681f09183780e2cef5b` (`#335`+`#348` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Transport POLL_ONLY | `DriverLiveSessionProjectionService.TRANSPORT_MODE` | Unit + static gate |
| Payment display DISABLED | `PAYMENT_DISPLAY_MODE` / driver policy | Static gate + node tests |
| No fabricated confirmed energy | `DeliveredEnergyStatus` UNKNOWN/UNCERTAIN ≠ invented zero | Foundation + gate |
| Accepted≠charging | `acceptedCommandImpliesCharging() === false` | Node test |
| Observed≠payment/charging | FRESH → `session.status.observed`; still no payment/settled | Node test |
| Suspicious STREAMING/ENABLED/SETTLED refused | `interpretLiveSessionSnapshot` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-drv-05-live-session-contract.py

cd services/station-service
./mvnw -Dtest=DriverLiveSessionProjectionServiceTests,DeliveredEnergyCalculatorTests test

cd apps/driver-web
node --test tests/live-session-policy.test.mjs
```

## Coordination

- Avoids open `#308` `#319` `#321` `#322` `#324` `#327` `#334` `#335` `#337`–`#355` (incl. `#354` PAY-02 / `#355` INT-03).
- Avoids Worker B ADM-03 `#350` and Worker C FLT-01 `#351` / DRV-10 `#346`.
- Complements `#316` stop Accepted→OBSERVED without claiming live charging UI.

## Explicit non-claims

- WebSocket/SSE streaming transport / licensed payment success UI
- Closure of #32 / #64
- `CommercialActivationGate` (remains unwired; gates DISABLED)
