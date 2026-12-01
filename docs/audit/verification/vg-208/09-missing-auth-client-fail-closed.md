# VG-208 — Missing AuthorizationClient fail-closed on remote start

- **Refs**: [#10](https://github.com/Suthankan1/voltgrid/issues/10), [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #10)
- **Base**: main after #190 (`6d2bdca`)

## Change

`StationCommandDispatchRelay.authorize` no longer treats a null `AuthorizationClient` as an implicit allow for `RequestStartTransaction`.

| Mode | Missing client behavior |
|---|---|
| `voltgrid.authorization.required-for-remote-start=true` (default) | Reject with `AUTHORIZATION_CLIENT_MISSING`; no WebSocket CALL |
| `voltgrid.authorization.required-for-remote-start=false` (explicit local fixtures only) | Compatibility allow retained when AuthorizationClient is intentionally absent |

`RequestStopTransaction` remains unaffected (no idToken authorization path).

## Tests

```bash
cd services/station-service
./mvnw -Dtest=StationCommandMissingAuthClientIntegrationTests,StationCommandLifecycleIntegrationTests,StationCommandTimeoutReconnectIntegrationTests,StationCommandDispatchRecoveryIntegrationTests test
```

## Not claimed

- Physical charger acceptance, multi-process relay ownership crash window, live RFID hardware matrix.
- Closure of #10 / #64.
