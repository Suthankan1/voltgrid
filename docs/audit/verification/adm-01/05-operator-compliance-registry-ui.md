# ADM-01 — operator compliance registry UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#17](https://github.com/Suthankan1/voltgrid/issues/17) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `complianceRegistryStatus` + `complianceAuthorityRecords` + `evaluateCommercialActivation` into operator-web `/compliance`. Counsel stays **UNVERIFIED_BY_DEFAULT**; commercial activation stays **withheld**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `d387738a` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getComplianceRegistrySnapshot` | API + model tests |
| Fail-closed policy | `interpretComplianceRegistryStatus` | Policy test |
| `/compliance` chrome | gate copy + authority records | Page + component test |
| Activation | always withheld in UI | Model + chrome |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/compliance-registry-policy.test.mjs tests/compliance-registry-model.test.mjs tests/compliance-registry-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs

python3 tests/infrastructure/verify-adm-01-compliance-registry-ui-contract.py
```

## Not claimed

- Full #17 / #64 closure
- Counsel verification of Sri Lankan instruments
- Commercial go-live / CommercialActivationGate enablement
- Mutation chrome for authority create/review in this slice
