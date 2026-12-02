# AUTH-01 Verification

Verification evidence for **AUTH-01: RFID/token management** ([Issue #22](https://github.com/Suthankan1/voltgrid/issues/22)).

## Reports

- [01-rfid-token-lifecycle-foundation.md](01-rfid-token-lifecycle-foundation.md) — Tenant-scoped issue/assign/revoke, org-aware authorize, fingerprint-only persistence and audit.
- [02-operator-token-graphql-surface.md](02-operator-token-graphql-surface.md) — Station GraphQL + operator `/admin/tokens` product surface over Authorization Service lifecycle APIs.
- [03-rfid-token-tip-regression.md](03-rfid-token-tip-regression.md) — Tip regression + static Mac contract (fingerprint-only; gates DISABLED; no physical RFID claim).
- [05-operator-tokens-ui.md](05-operator-tokens-ui.md) — Operator `/admin/tokens` fail-closed gates; live authorize DISABLED.
