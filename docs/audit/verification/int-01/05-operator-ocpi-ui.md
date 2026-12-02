# INT-01 — operator OCPI UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#45](https://github.com/Suthankan1/voltgrid/issues/45) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `ocpiStatus` + `ocpiCredentialHandshakes` into operator-web `/ocpi`. Live partner module sync stays **DISABLED**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `db35ff4a` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getOcpiSnapshot` | API + model tests |
| Fail-closed policy | `interpretOcpiStatus` | Policy test |
| `/ocpi` chrome | gate copy + sandbox handshakes | Page + component test |
| Live partner sync | always disabled | Policy + chrome |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/ocpi-policy.test.mjs tests/ocpi-model.test.mjs tests/ocpi-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs

python3 tests/infrastructure/verify-int-01-ocpi-contract.py
```

## Not claimed

- Full #45 / #64 closure
- Live partner module sync / Locations/Tariffs/Tokens/Sessions/CDRs/Commands
- `CommercialActivationGate` wiring
- Negotiate-sandbox mutation chrome in this slice
