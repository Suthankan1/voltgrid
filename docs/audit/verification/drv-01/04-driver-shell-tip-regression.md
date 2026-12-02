# DRV-01 — driver PWA shell tip regression (live gates DISABLED)

Dated 2026-12-02 (Asia/Colombo). Refs [#30](https://github.com/Suthankan1/voltgrid/issues/30) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #30).

Original cells [01-…](01-driver-pwa-shell-foundation.md), [02-…](02-driver-shell-status-ui-wire.md), [03-…](03-driver-shell-graphql-surface.md). Re-verifies driver shell routes + fail-closed `driverShellStatus` on tip with **gates DISABLED**: `liveRemoteStartStop`, `licensedPaymentCapture`, `licensedMapTiles`, offline financial cache, charger-offline auth all false. `shellRoutesDocumented=true`. `CommercialActivationGate` unwired.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `06154082a6ceb7ac6100a731867e1fe2398ab4e3` (`06154082` on `main`) |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Feature gates false | `DriverFeatureGates` | Node tests |
| Status view | `DriverShellStatusView.current` | Static gate |
| GraphQL | `driverShellStatus` | Controller tests |
| Fail-closed client | `driver-shell-status-policy` | Node tests |
| Offline finance | `offline-shell-policy` | Foundation tests |

## Automated evidence

```bash
python3 tests/infrastructure/verify-drv-01-driver-shell-contract.py

cd apps/driver-web
node --test tests/driver-shell-foundation.test.mjs tests/driver-shell-status-policy.test.mjs

cd services/station-service
./mvnw -Dtest=DriverShellGraphQlControllerTests test
```

## Coordination

- Avoids Worker B/C lanes and open residual PRs.
- Distinct from DRV-02 discovery / DRV-04 remote-start.

## Explicit non-claims

- Full Next.js driver UI / OIDC driver identity
- Live start/stop, payment capture, map tiles
- Closure of #30 / #64
- `CommercialActivationGate` (remains unwired; gates DISABLED)
