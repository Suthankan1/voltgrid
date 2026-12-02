# DRV-04 driver SIMULATOR command chrome

Dated 2026-12-02 (Asia/Colombo). Frontend residual for [#31](https://github.com/Suthankan1/voltgrid/issues/31) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `a3ddb449` (post `#464` on `main`) |

## Scope

1. Driver `/session` evaluate panel over landed `driverRequestStartTransaction` / `driverRequestStopTransaction`.
2. Fail-closed presentation: `liveRemoteStartStop` stays false; `mayObserveAsLive` stays false.
3. SIMULATOR `ACCEPTED_FOR_DISPATCH` may be observed as sandbox success only (`mayObserveAsSimulator`).
4. Suspicious LIVE/ENABLED ACCEPTED payloads refuse to live claims.
5. `CommercialActivationGate`, payments, partner/OCPI, PnC, and V2G stay unwired / DISABLED.

## Contract under test

| Cell | Mechanism | Evidence |
| --- | --- | --- |
| Live submit blocked | `buildDriverCommandChromeModel` / feature gates | Node tests |
| SIMULATOR observe | `presentDriverCommandDecision` | Node tests |
| Suspicious LIVE refused | interpret + present | Node tests |
| Session chrome wire | `SimulatorCommandPanel` on `/session` | Page + Mac gate |

## Automated evidence

```bash
cd apps/driver-web
node --test tests/driver-command-policy.test.mjs tests/driver-command-model.test.mjs

python3 tests/infrastructure/verify-drv-04-remote-start-contract.py
```

## Not claimed

- Physical / production LIVE hardware enablement
- Full #31 acceptance (payment/quote prerequisites, native-language review)
- Closure of #31 / #64
- Partner/OCPI/PnC/V2G/`CommercialActivationGate` enablement
