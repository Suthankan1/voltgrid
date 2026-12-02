# DRV-05 — live session poll UI wire

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#32](https://github.com/Suthankan1/voltgrid/issues/32) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `driverLiveSession` into driver-web `/session` as a **poll-only** projection. Payment display stays **DISABLED**. **Accepted≠charging**; **Observed≠payment**. Live remote start/stop remains DISABLED. No invented energy or settlement totals for missing/unconfigured targets.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `904cf084` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getDriverLiveSession` → `driverLiveSession` | Node API test |
| Fail-closed chrome | `buildSessionChromeModel` | Chrome model test |
| `/session` surface | poll projection + gate copy | Page wire |
| Payment / streaming | DISABLED / POLL_ONLY | Policy + chrome |

## Automated evidence

```bash
cd apps/driver-web
node --test tests/live-session-api.test.mjs tests/live-session-policy.test.mjs tests/driver-chrome-model.test.mjs

python3 tests/infrastructure/verify-drv-05-live-session-contract.py
```

## Not claimed

- Full #32 closure
- WebSocket / SSE streaming transport
- Live remote start/stop product actions
- Licensed payment success / settled cost UI
