# PAY-01 tariff quote GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#24](https://github.com/Suthankan1/voltgrid/issues/24) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Station GraphQL `tariffVersions(organizationId)` over `TariffVersionLifecycleService`.
2. Mutation `createTariffQuote` freezes immutable quote snapshots via `TariffQuoteService`.
3. `paymentCaptureEnabled` always `false` on quote responses; `CommercialActivationGate` stays unwired.
4. Authorization via tenant `TARIFF_READ`.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=TariffQuoteServiceTests,TariffVersionLifecycleServiceTests,TariffGraphQlControllerTests test
# BUILD SUCCESS
```

## Not claimed

- Operator tariff editor UI
- Licensed payment capture / settlement
- Counsel-verified tax instruments
- Closure of #24 / #64

Tip regression: [03-versioned-tariff-tip-regression.md](03-versioned-tariff-tip-regression.md).
