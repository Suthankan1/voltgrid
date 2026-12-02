# DRV-08 — reservations tip regression

Dated 2026-12-02 (Asia/Colombo). Refs [#52](https://github.com/Suthankan1/voltgrid/issues/52) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #52).

Original cells [01-…](01-reservations-foundation.md), [02-…](02-jpa-reservation-store.md), [03-…](03-reservation-graphql-surface.md). Re-verifies local REQUESTED/PENDING holds and **gates DISABLED** (`ChargerConfirmedReservationMode.DISABLED`; `chargerConfirmed` never true; payment capture stays false). Local booking is never a charger guarantee.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332f9bd59be5ce7e8dc4f86c1ff125ac493` (`#341`+`#343`+`#357` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Schema reservations | Flyway `V40__reservation_foundation.sql` | Migration tests |
| Charger-confirmed DISABLED | `ReservationService.CHARGER_CONFIRMED_MODE` | Unit + GraphQL |
| No charger claim | Gate/view hard-codes `chargerConfirmed=false` | GraphQL asserts |
| Payment capture off | `paymentCaptureEnabled=false` + fee disclosure | Gate status view |
| Driver policy mirror | `reservation-policy.ts` | Node test |

## Automated evidence

```bash
python3 tests/infrastructure/verify-drv-08-reservations-contract.py

cd services/station-service
./mvnw -Dtest=ReservationServiceTests,ReservationMigrationTests,ReservationGraphQlControllerTests,JpaReservationStoreIntegrationTests test

cd apps/driver-web
node --test tests/reservation-policy.test.mjs
```

## Coordination

- Avoids open PRs including CORE-05 (Worker A) and `#308`, `#319`–`#322`, `#324`, `#327`, `#334`, `#337`–`#340`, `#342`, `#346`–`#347`, `#349`–`#356`, `#358`–`#368`.

## Explicit non-claims

- Charger-confirmed / OCPI reservation promotion
- Live booking UI / notifications
- Payment capture / CommercialActivationGate enablement
- Closure of #52 / #64
