# DRV-08 Verification

Verification evidence for **DRV-08: Reservations** ([Issue #52](https://github.com/Suthankan1/voltgrid/issues/52)).

## Reports

- [01-reservations-foundation.md](01-reservations-foundation.md)
- [02-jpa-reservation-store.md](02-jpa-reservation-store.md)
- [03-reservation-graphql-surface.md](03-reservation-graphql-surface.md)
- [04-reservations-tip-regression.md](04-reservations-tip-regression.md)
- [05-driver-reservations-ui.md](05-driver-reservations-ui.md) — `/reservations` chrome; charger-confirmed/payment claims DISABLED.

## Reports

- [01-reservations-foundation.md](01-reservations-foundation.md) — Local holds; `ChargerConfirmedReservationMode.DISABLED`.
- [02-jpa-reservation-store.md](02-jpa-reservation-store.md) — Durable JPA store on V40; charger-confirmed remains DISABLED.
- [03-reservation-graphql-surface.md](03-reservation-graphql-surface.md) — GraphQL gate/list/request/cancel; `chargerConfirmed` never true.
- [04-reservations-tip-regression.md](04-reservations-tip-regression.md) — Tip re-verification; charger-confirmed remains DISABLED.
