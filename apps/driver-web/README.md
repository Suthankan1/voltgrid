# VoltGrid Driver Web (shell foundation)

DRV-01 mobile-first PWA **shell** for the driver journey. This slice defines routes, feature gates, installable manifest metadata, and offline cache policy.

## Gates (remain disabled)

- Live remote start/stop
- Licensed payment capture / gateway
- Licensed map tiles
- Offline caching of sensitive financial data
- Native translation review completion

Discovery list UI and live charging journeys are follow-on slices. Prefer the station-service discovery API (DRV-02) for list results; do not invent coordinates or availability.

## Test

```sh
cd apps/driver-web
node --test tests/*.test.mjs
```
