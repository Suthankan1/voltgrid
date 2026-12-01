# DRV-02 discovery API foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#29](https://github.com/Suthankan1/voltgrid/issues/29).

## Scope

1. `StationDiscoveryQueryService` — viewport-bounded list discovery with power/connector/accessibility/min-power filters and pagination (max page 50).
2. Sites without coordinates or non-ACTIVE status are omitted (never invent pins; no private/inactive sites).
3. Availability summary: STALE/UNKNOWN never treated as definitive free capacity; `requireDefinitiveAvailability` excludes them.
4. `MapProviderMode.DISABLED` — licensed map tiles/basemap stay unwired; results are list-accessible.

Payments/licensed gateway remain disabled. Native translation review remains external.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=StationDiscoveryQueryServiceTests test
# BUILD SUCCESS
```

## Not claimed

- Licensed map tiles, geocoder, or directions handoff
- Driver mobile UI for discovery
- Closure of #29
