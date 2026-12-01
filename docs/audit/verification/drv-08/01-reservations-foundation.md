# DRV-08 reservations foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#52](https://github.com/Suthankan1/voltgrid/issues/52).

## Scope

1. Flyway `V40__reservation_foundation.sql` — reservation requests with idempotency + overlap index.
2. `ReservationService` — REQUESTED/PENDING/REJECTED/EXPIRED/CANCELED/NO_SHOW; capability gate; conflict detection.
3. `ChargerConfirmedReservationMode.DISABLED` — local booking is never a charger guarantee; OCPI confirm gated.
4. Fee disclosure present; payment capture remains disabled.
5. Driver-web `reservation-policy` mirrors gates.

Partner APIs, OCPI, payments, and `CommercialActivationGate` remain disabled. `RoamingExportMode` remains DISABLED.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=ReservationServiceTests,ReservationMigrationTests,StationServiceApplicationTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/reservation-policy.test.mjs
# pass
```

## Not claimed

- Charger-confirmed / OCPI reservation
- Live notification/UI shell for bookings
- Closure of #52
