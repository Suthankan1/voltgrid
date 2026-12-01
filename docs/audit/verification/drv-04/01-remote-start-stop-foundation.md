# DRV-04 remote start/stop foundation

Dated 2026-12-01 (Asia/Colombo). Technical foundation for [#31](https://github.com/Suthankan1/voltgrid/issues/31).

## Scope

1. `DriverRemoteCommandService` evaluates start/stop with server-side target, ownership, idempotency, OPS-01 capability, and CORE-04 freshness checks.
2. `LiveHardwareDispatchMode.DISABLED` — eligible requests still return `DENIED_LIVE_HARDWARE_DISABLED` and never enqueue OCPP outbox / WebSocket CALL.
3. Stop requires an owned session transaction id (foreign/blank session denied).
4. Driver-web `driver-command-policy` mirrors DISABLED and keeps `liveRemoteStartStop` gated off.

Map tiles and real payments stay disabled. Native translation review remains external.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=DriverRemoteCommandServiceTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/driver-command-policy.test.mjs
# pass
```

## Not claimed

- Live hardware or simulator-backed driver start/stop in product path
- Dedicated DRIVER OIDC role (GraphQL surface uses DRIVER_COMMAND on existing tenant roles — see [02-driver-command-graphql-surface.md](02-driver-command-graphql-surface.md))
- Closure of #31
