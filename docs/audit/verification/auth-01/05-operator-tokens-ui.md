# AUTH-01 — operator RFID tokens UI (fail-closed)

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#22](https://github.com/Suthankan1/voltgrid/issues/22) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Surfaces fail-closed AUTH-01 gates on operator `/admin/tokens`: fingerprint/suffix inventory only; **live charger authorize**, physical reader acceptance, and **CommercialActivationGate stay DISABLED**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `2fbac0b0` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Gate policy | `interpretRfidTokenGate` / `mayAuthorizeOnLiveCharger` | Policy test |
| Suffix-only inventory | `isSuffixOnlyInventoryValue` + `/admin/tokens` | Policy + page contract |
| Operator chrome | Gate banner on tokens page | Page snippets |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/rfid-token-policy.test.mjs
pnpm exec tsc --noEmit

python3 tests/infrastructure/verify-auth01-rfid-token-contract.py
```

## Not claimed

- Full #22 / #64 closure
- Physical RFID reader / live charger authorize acceptance
- Wiring CommercialActivationGate
- Offline SendLocalList (AUTH-02)
