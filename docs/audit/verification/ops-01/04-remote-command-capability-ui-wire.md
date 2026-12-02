# OPS-01 — Remote-command capability UI wire

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `d3c11be8bb934d2fa8637d1d7f035dd0f9a504ff` (`d3c11be8` on `main`) |

Dated 2026-12-02 (Asia/Colombo). Frontend residual over landed GraphQL
`remoteCommandCapabilityStatus` ([03-…](03-remote-command-capability-graphql-surface.md)).
Refs [#23](https://github.com/Suthankan1/voltgrid/issues/23) /
[#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

## Scope

1. Operator BFF query for `remoteCommandCapabilityStatus(organizationId)`.
2. Fail-closed interpretation — unlock/reset/ChangeAvailability/firmware and
   `commercialActivationWired` never enable UI controls even if a payload claims so.
3. Station detail **Extended commands** panel surfaces GraphQL flags + status source.

Does **not** edit `station.graphqls`. Live hardware / commercial activation stay DISABLED.

## Evidence

```bash
cd apps/operator-web
node --test \
  tests/remote-command-capability-api.test.mjs \
  tests/station-detail-components.test.mjs \
  tests/station-detail-model.test.mjs \
  tests/remote-command-policy.test.mjs
```


## Not claimed

- Unlock/reset/ChangeAvailability/firmware enablement
- Physical charger acceptance
- Closure of #23 / #64
