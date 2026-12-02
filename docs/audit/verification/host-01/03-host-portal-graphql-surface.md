# HOST-01 host portal GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#38](https://github.com/Suthankan1/voltgrid/issues/38) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Spring-wire `HostPortalQueryService` with Site + ChargingStation persistence ports.
2. Queries `hostPortalStatus`, `hostOwnedSites`, `hostOwnedSite`, `hostFinanceView`.
3. Finance views stay DISABLED (fail-closed `HOST_FINANCE_DISABLED`); `uptimeClaimAllowed` always false.
4. Assignment-scoped reads only; unassigned sites return `HOST_SITE_ACCESS_DENIED`.
5. Authorization via tenant `SITE_READ`; authenticated host user id required.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=HostPortalQueryServiceTests,HostPortalGraphQlControllerTests test
# BUILD SUCCESS
```

## Not claimed

- Host UI shell / finance-enabled release
- Invented uptime percentages or reconciled revenue
- Closure of #38 / #64
- Live CommercialActivationGate / payment / partner enablement

Tip regression: [04-site-host-tip-regression.md](04-site-host-tip-regression.md).
