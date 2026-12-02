# ADM-02 — operator privacy retention UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#18](https://github.com/Suthankan1/voltgrid/issues/18) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `privacyRetentionStatus` + `dryRunPublishedOutboxRetention` into operator-web `/privacy`. Counsel stays **UNVERIFIED_BY_COUNSEL**; destructive personal-data purge stays **DISABLED**.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `e19ba997` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Fetch | `getPrivacyRetentionSnapshot` | API + model tests |
| Fail-closed policy | `interpretPrivacyRetentionStatus` | Policy test |
| `/privacy` chrome | gate copy + count-only dry-run | Page + component test |
| Destructive purge | always disabled | Policy + chrome |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/privacy-retention-policy.test.mjs tests/privacy-retention-model.test.mjs tests/privacy-retention-components.test.mjs tests/routes.test.mjs tests/shell.test.mjs

python3 tests/infrastructure/verify-adm-02-privacy-retention-ui-contract.py
```

## Not claimed

- Full #18 / #64 closure
- PDPA counsel verification
- Consent / export / erasure workflows
- Destructive personal-data purge enablement
