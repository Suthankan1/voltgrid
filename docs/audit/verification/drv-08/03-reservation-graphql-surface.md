# DRV-08 reservation GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#52](https://github.com/Suthankan1/voltgrid/issues/52) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. GraphQL `reservationGateStatus`, `driverReservations`, `driverReservation`.
2. Mutations `requestReservation` / `cancelReservation` for ownership-scoped local holds.
3. `chargerConfirmedMode` stays `DISABLED`; `chargerConfirmed` never true in this surface.
4. Payment capture stays DISABLED; fee disclosure is informational only.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=ReservationGraphQlControllerTests,ReservationServiceTests test
# BUILD SUCCESS
```

## Not claimed

- Charger-confirmed / OCPI reservation promotion
- Live booking UI / notifications
- Closure of #52 / #64
- Partner/OCPI/payment enablement

Tip regression: [04-reservations-tip-regression.md](04-reservations-tip-regression.md).
