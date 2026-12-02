# CORE-03 — Connector capability operator UI

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `a3ddb449cd9facc5c1504638887f63999d1259f8` (`a3ddb449` on `main` after #464) |

Dated 2026-12-02 (Asia/Colombo). Frontend residual over landed GraphQL
`updateConnectorCapability` ([02-…](02-connector-capability-graphql-update.md)).
Refs [#20](https://github.com/Suthankan1/voltgrid/issues/20) /
[#64](https://github.com/Suthankan1/voltgrid/issues/64) only.

## Scope

1. Station detail connectors section shows capability ratings (Unknown when null).
2. Operator-asserted metadata form posts `updateConnectorCapability` with optimistic
   `expectedCapabilityVersion`; blank fields submit as unknown.
3. Fail-closed gates — hardware verification stays **DISABLED**; supported-command JSON
   is never invented or edited here. No new `ADMIN_NAV` item (tip length remains **7**).

Does **not** edit `station.graphqls`. Live hardware / commercial activation stay DISABLED.

## Evidence

```bash
cd apps/operator-web
node --test \
  tests/connector-capability-policy.test.mjs \
  tests/station-detail-components.test.mjs
```

## Not claimed

- Hardware verification / simulator reconciliation
- Supported-commands JSON editing or remote-command enablement
- Closure of #20 / #64
