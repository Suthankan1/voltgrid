# VoltGrid Driver Web

DRV-01 / DRV-06 mobile-first PWA shell for the driver journey. Next.js App Router
chrome covers `/discover`, `/qr`, `/session`, `/history`, `/vehicles`, `/support`,
and a disabled `/payment` state. Live charging and licensed payments stay gated.

## Gates (remain disabled)

- Live remote start/stop
- Licensed payment capture / gateway
- Licensed map tiles
- Offline caching of sensitive financial data
- Native translation review completion

Discovery list presentation policy (`discovery-list-policy`) interprets DRV-02
`discoverSites` payloads fail-closed (map tiles DISABLED; STALE/UNKNOWN never
definitive free). `driver-shell-status-policy` / `driver-shell-status-api` wire
landed `driverShellStatus` fail-closed. History uses `driverChargingHistory`
with export DISABLED. Do not invent coordinates, availability, or receipt totals.

## Dev

```sh
cd apps/driver-web
pnpm install
pnpm dev
```

Optional: `STATION_GRAPHQL_URL`, `STATION_GRAPHQL_AUTHORIZATION`, `DRIVER_ORGANIZATION_ID`,
and viewport overrides `DRIVER_DISCOVERY_SOUTH_LAT` / `WEST_LNG` / `NORTH_LAT` / `EAST_LNG`.

## Test

```sh
cd apps/driver-web
node --test tests/*.test.mjs
```
