# DRV-03 Verification

Verification evidence for **DRV-03: Vehicle profile / compatibility** ([Issue #40](https://github.com/Suthankan1/voltgrid/issues/40)).

## Reports

- [01-vehicle-profile-foundation.md](01-vehicle-profile-foundation.md)
- [02-jpa-driver-vehicle-store.md](02-jpa-driver-vehicle-store.md)
- [03-vehicle-graphql-surface.md](03-vehicle-graphql-surface.md)
- [04-vehicle-profile-tip-regression.md](04-vehicle-profile-tip-regression.md)
- [05-driver-vehicle-profile-ui.md](05-driver-vehicle-profile-ui.md) — `/vehicles` chrome over landed GraphQL; claims stay DISABLED.

## Reports

- [01-vehicle-profile-foundation.md](01-vehicle-profile-foundation.md) — USER_DECLARED vehicles; `VehicleCatalogueMode.UNVERIFIED_ONLY`.
- [02-jpa-driver-vehicle-store.md](02-jpa-driver-vehicle-store.md) — Durable JPA store on V36; verified catalogue remains gated.
- [03-vehicle-graphql-surface.md](03-vehicle-graphql-surface.md) — GraphQL catalogue/vehicles/compatibility; claims stay false.
- [04-vehicle-profile-tip-regression.md](04-vehicle-profile-tip-regression.md) — Tip re-verification; catalogue remains UNVERIFIED_ONLY.
