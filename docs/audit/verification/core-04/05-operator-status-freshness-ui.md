# CORE-04 — operator status freshness UI

Dated 2026-12-02 (Asia/Colombo). Product UX residual for [#21](https://github.com/Suthankan1/voltgrid/issues/21) / programme [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen/close).

Wires authenticated Station GraphQL `connectorStatusFreshnessPolicy` into station-detail connectors chrome and surfaces per-connector `statusFreshness` trust labels. **STALE/UNKNOWN never count as free capacity**; `commercialActivationWired` stays false.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `52910b50` |

## Contract under test

| Cell | Mechanism | Tip evidence |
| --- | --- | --- |
| Policy fetch | `getConnectorStatusFreshnessPolicy` | API + policy tests |
| Fail-closed gates | `interpretStatusFreshnessPolicy` | Policy test |
| Connector trust labels | `isHonestlyDefinitivelyAvailable` + ConnectorCard | Model + component tests |
| Station connectors section | freshness banner | Component test |

## Automated evidence

```bash
cd apps/operator-web
node --test tests/status-freshness-policy.test.mjs tests/station-detail-model.test.mjs tests/station-detail-components.test.mjs

python3 tests/infrastructure/verify-core-04-status-freshness-contract.py
```

## Not claimed

- Full #21 / #64 closure
- Discovery productization / map tiles
- Measured stale-rate SLOs
- Treating STALE as available
