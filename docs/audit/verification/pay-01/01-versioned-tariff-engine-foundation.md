# PAY-01 versioned tariff engine foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#24](https://github.com/Suthankan1/voltgrid/issues/24).

## Scope

1. Flyway `V30__versioned_tariff_engine_foundation.sql` — `tariff_versions` + append-only `tariff_quote_snapshots`; LKR-only; scope key checks; runtime grants.
2. Domain: tenant/site/EVSE-scoped versions, energy/time/session/idle components, `HALF_UP_SCALE_2` rounding, meter quality → `NEEDS_REVIEW` (no invented energy cost).
3. `TariffBillCalculator` deterministic BigDecimal math; `TariffVersionSelector` EVSE > SITE > ORGANIZATION with Asia/Colombo instant windows.
4. `TariffVersionLifecycleService` publishes immutable versions (`TARIFF_MANAGE`); unauthorized edits denied + audited; in-place component mutation rejected.
5. `TariffQuoteService` freezes quote snapshots; recalculation uses snapshot components, not later live tariffs.

Commercial activation stays counsel-gated; this slice does **not** wire `CommercialActivationGate`. No payment gateway, partner OCPI tariffs, or verified tax rates.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=TariffBillCalculatorTests,TariffVersionSelectorTests,TariffVersionLifecycleServiceTests,TariffQuoteServiceTests,VersionedTariffEngineMigrationTests test
# BUILD SUCCESS
```

## Not claimed

- Operator UI / GraphQL tariff editor or driver quote API surface
- Licensed payment capture, receipts, refunds, or settlement
- Counsel-verified Sri Lankan tax instruments
- Closure of #24
