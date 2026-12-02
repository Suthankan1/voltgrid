# FLT-01 fleet portal — tip regression

Dated 2026-12-02 (Asia/Colombo). Product foundation residual for [#41](https://github.com/Suthankan1/voltgrid/issues/41) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #41).

Tip-refreshes [01-fleet-depot-foundation.md](01-fleet-depot-foundation.md), [02-jpa-fleet-store.md](02-jpa-fleet-store.md), and [03-fleet-portal-graphql-surface.md](03-fleet-portal-graphql-surface.md) on current `main`: Flyway V37 + `JpaFleetStore` remain the durable path, GraphQL portal queries/mutations stay `ORG_READ` / `ORG_MANAGE`-gated, readiness stays fail-closed on `MISSING`/`STALE`, and `FleetFinanceViewMode.DISABLED` continues to reject finance views. Commercial / partner / OCPI / payment gates remain **DISABLED**. No fleet pilot UI or corporate billing claim.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `22d55332` (post `#344`/`#345` on `main`; includes `#315`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fleet/depot schema | Flyway `V37__fleet_depot_foundation.sql` | fleets + assignments + memberships |
| Durable store | `JpaFleetStore` (in-memory demoted to unit tests) | `JpaFleetStoreIntegrationTests` |
| Portal service | `FleetPortalService` — isolation, immutable history, finance DISABLED | `FleetPortalServiceTests` |
| GraphQL surface | `fleetPortalStatus` / `fleets` / history / readiness / fail-closed finance + `createFleet` / `assignFleetVehicle` | `FleetPortalGraphQlController` + schema |
| Operator policy mirror | `fleet-portal-policy` finance DISABLED + no invented readiness | `fleet-portal-policy.test.mjs` |
| Live / commercial gates | Stay DISABLED — no `CommercialActivationGate` / OCPI / payment enablement | Explicit non-claim |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=FleetPortalServiceTests,JpaFleetStoreIntegrationTests,FleetPortalGraphQlControllerTests,FleetDepotMigrationTests test

cd ../../apps/operator-web
node --test tests/fleet-portal-policy.test.mjs

python3 tests/infrastructure/verify-flt01-fleet-portal-contract.py
```

## Coordination

- Avoids Worker A OPS-02 and Worker B HOST-01.
- Avoids open peer lanes (`#308` OPS-01 UI, `#316`/`#319`/`#322`/`#327`/`#334`/`#337`/`#340`/`#342`/`#346`).

## Not claimed

- Closure of [#41](https://github.com/Suthankan1/voltgrid/issues/41) or [#64](https://github.com/Suthankan1/voltgrid/issues/64)
- Fleet pilot UI / corporate billing agreement
- Invented readiness or reconciled cost exports
- Partner/OCPI/payment/`CommercialActivationGate` enablement
