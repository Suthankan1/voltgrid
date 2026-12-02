# DRV-02 discovery GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#29](https://github.com/Suthankan1/voltgrid/issues/29) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. `StationDiscoveryCatalogService` — builds discovery candidates from Site + Station + Connector persistence for an organization.
2. Station GraphQL `discoverSites(input)` — viewport + filters + pagination over `StationDiscoveryQueryService`.
3. `mapProviderMode` always reports `DISABLED` (licensed map tiles unwired).
4. STALE/UNKNOWN availability remains non-definitive; `requireDefinitiveAvailability` excludes them.
5. Authorization: tenant `STATION_READ` on the requested organization.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=StationDiscoveryQueryServiceTests,StationDiscoveryCatalogServiceTests,MultiTenantStationGraphQlTests test
# BUILD SUCCESS
```

## Not claimed

- Licensed map tiles / geocoder / directions handoff (PWA list chrome: see [05-discover-sites-list-ui-wire.md](05-discover-sites-list-ui-wire.md))
- Cross-tenant public marketplace listing without organization scope
- Closure of #29 / #64
- Any live payment / partner / OCPI / CommercialActivationGate enablement
