# VoltGrid Driver Web (shell foundation)

DRV-01 mobile-first PWA **shell** for the driver journey. This slice defines routes, feature gates, installable manifest metadata, and offline cache policy.

## Gates (remain disabled)

- Live remote start/stop
- Licensed payment capture / gateway
- Licensed map tiles
- Offline caching of sensitive financial data
- Native translation review completion

Discovery list presentation policy (`discovery-list-policy`) interprets DRV-02
`discoverSites` payloads fail-closed (map tiles DISABLED; STALE/UNKNOWN never
definitive free). `driver-shell-status-policy` / `driver-shell-status-api` wire
landed `driverShellStatus` fail-closed (live remote/payment/map/offline-auth
stay DISABLED). `driver-journey-composition` walks shell→payment with live
gates denied. Full Next.js discover chrome remains a follow-on slice — do not
invent coordinates or availability.

## Test

```sh
cd apps/driver-web
node --test tests/*.test.mjs
```
