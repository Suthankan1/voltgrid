# VoltGrid Driver Web

DRV-01 / DRV-06 mobile-first PWA shell for the driver journey. Next.js App Router
chrome covers `/discover`, `/qr`, `/session`, `/history`, `/reservations`, `/waitlist`, `/route`, `/accessibility`, `/language`, `/support`, `/sign-in`,
and a disabled `/payment` state. Live charging and licensed payments stay gated.
Reservation chrome keeps charger-confirmed claims DISABLED.
OIDC sign-in is fail-closed: missing `DRIVER_WEB_ORIGIN` / OIDC env yields
unavailable chrome (shell still boots). Localization stays `UNVERIFIED_BY_NATIVE_REVIEW`. Waitlist chrome keeps guaranteed start DISABLED.
Accessibility chrome keeps inference DISABLED and never treats UNKNOWN as no.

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

Optional: `DRIVER_WAITLIST_STATION_ID` / `DRIVER_WAITLIST_EVSE_ID`, `DRIVER_ACCESSIBILITY_INCLUDE_STALE`, `STATION_GRAPHQL_URL`, `STATION_GRAPHQL_AUTHORIZATION`, `DRIVER_ORGANIZATION_ID`,
and viewport overrides `DRIVER_DISCOVERY_SOUTH_LAT` / `WEST_LNG` / `NORTH_LAT` / `EAST_LNG`.

Set `OPERATIONS_GRAPHQL_URL` to the Operations GraphQL endpoint to enable Driver
complaint submission and reference lookup. Driver forwards the active signed
session and tenant. With the endpoint unset, Driver shows intake as unavailable.

OIDC (optional for shell boot): `DRIVER_WEB_ORIGIN`, `OIDC_ISSUER`, `OIDC_CLIENT_ID`,
`OIDC_CLIENT_SECRET`, `OIDC_AUDIENCE`, and loopback `OIDC_LOCAL_HTTP=true` for fixtures.

## Test / CI gates

```sh
cd apps/driver-web
pnpm test
pnpm lint
pnpm typecheck
pnpm build
```

Driver Web CI runs the same four commands after a frozen `pnpm install`. Playwright E2E / a11y suites are not wired yet.


