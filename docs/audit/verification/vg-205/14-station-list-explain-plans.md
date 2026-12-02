# VG-205 — Station list EXPLAIN plans (V58 covering indexes)

Dated 2026-12-02 (Asia/Colombo). Refs [#7](https://github.com/Suthankan1/voltgrid/issues/7) and [#64](https://github.com/Suthankan1/voltgrid/issues/64) only (do not reopen #7; #7 is closed).

Ops query-plan cell already lives in [02-…](02-bounded-data-access-and-database-lifecycle.md). Station EXPLAIN remained Not-claimed in [07-…](07-membership-site-organization-list-bounds.md) / [08-…](08-station-graphql-workload.md). This residual closes that gap with a Mac-runnable Testcontainers Postgres 18.6 suite.

## Tip SHA

| Field | Value |
| --- | --- |
| Tip SHA (authoring) | `6ab8a56f02443bdd507ad731bab6240d7978f8f9` (`#329`+`#336` on `main`) |

## Contract under test

After Flyway through `V58`+, synthetic multi-tenant rows, and `ANALYZE`, `EXPLAIN (ANALYZE, BUFFERS)` for GraphQL-shaped list SQL must use the V58 covering indexes:

| List shape | Representative SQL | Expected index |
| --- | --- | --- |
| `stations` org page | `WHERE organization_id = ? ORDER BY id ASC LIMIT 101` | `idx_charging_stations_org_id` |
| `sites` org page | `WHERE organization_id = ? ORDER BY id ASC LIMIT 101` | `idx_sites_organization_id` |
| memberships org page | `WHERE organization_id = ? ORDER BY id ASC LIMIT 101` | `idx_org_memberships_org_id` |
| transactions started order | `ORDER BY started_at DESC, station_id, transaction_id LIMIT 101` | `idx_charging_transactions_started` |

## Automated evidence

```bash
cd services/station-service
./mvnw -Dtest=Vg205StationListExplainPlanIntegrationTests,Vg205ListIndexAndRowVersionMigrationTests test

python3 tests/infrastructure/verify-vg205-station-explain-contract.py
```

## Not claimed

- Production-volume EXPLAIN campaigns or cold-cache SLA numbers
- Closure of #7 / #64
- DRV discover/history page-bounds tip regression (`#315` / `13-…`)
- Worker A cardinality (`#324`) / Worker C same-aggregate (`#325`) lanes
