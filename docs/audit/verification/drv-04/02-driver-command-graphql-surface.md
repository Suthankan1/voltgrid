# DRV-04 driver command GraphQL surface

Dated 2026-12-01 (Asia/Colombo). Product surface slice for [#31](https://github.com/Suthankan1/voltgrid/issues/31) / [#64](https://github.com/Suthankan1/voltgrid/issues/64).

## Scope

1. Station GraphQL mutations `driverRequestStartTransaction` / `driverRequestStopTransaction` over `DriverRemoteCommandService`.
2. Ownership subject taken from authenticated `SecurityContext` (blank/missing → denied).
3. Authorization via `Permission.DRIVER_COMMAND` (ORG_OWNER/ADMIN, OPERATOR, TECHNICIAN, SUPPORT, FINANCE; not SITE_HOST).
4. `LiveHardwareDispatchMode.DISABLED` — decisions return fail-closed dispositions; `dispatched=false`; no OCPP outbox / WebSocket CALL.
5. Driver-web `interpretDriverCommandDecision` refuses to treat suspicious ACCEPTED/ENABLED payloads as live while product gates stay off.

## Evidence

```bash
cd services/station-service
./mvnw -Dtest=DriverRemoteCommandServiceTests,MultiTenantStationGraphQlTests test
# BUILD SUCCESS

cd apps/driver-web
node --test tests/driver-command-policy.test.mjs
# pass
```

## Not claimed

- Live hardware / simulator-backed driver start/stop in product path
- Dedicated DRIVER OIDC role (uses DRIVER_COMMAND on existing tenant roles)
- Driver PWA page chrome / OIDC BFF (shell policies only)
- Closure of #31 / #64
- Any live payment / partner / OCPI / CommercialActivationGate enablement
