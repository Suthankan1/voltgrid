# VG-202 / SEC-04 — Audit runtime database role

- **Issue**: [#16](https://github.com/Suthankan1/voltgrid/issues/16)
- **Branch**: `remediation/vg-202-audit-runtime-db-role`
- **Migration**: `V25__administrative_audit_runtime_role.sql`

## Capability

Creates PostgreSQL role `voltgrid_station_runtime` with `SELECT` and `INSERT` on `administrative_audit_events` only. `UPDATE`, `DELETE` and `TRUNCATE` are revoked at the privilege layer. V17 append-only triggers continue to block rewrite attempts by table owners and privileged principals.

Production application logins should be granted membership in `voltgrid_station_runtime` (or equivalent) for audit access. Database `CONNECT` grants remain an operator bootstrap concern outside this migration.

## Tests

| Test | Result |
| --- | --- |
| `AdministrativeAuditRuntimeRoleTests.runtimeRoleMayInsertAndSelectButNotRewriteAuditEvents` | Pass — insert/select allowed; update/delete/truncate → permission denied |
| `AdministrativeAuditRuntimeRoleTests.migrationOwnerStillBlockedByAppendOnlyTrigger` | Pass — owner rewrite blocked by V17 trigger |
| `HistoricalStationMigrationTests.freshInstallValidates` | Pass — current version `25` |

## Not claimed (at merge of this document)

- Wiring `STATION_DB_USER` exclusively to the runtime role for every station-service table — continued in [11-restricted-runtime-database-login.md](11-restricted-runtime-database-login.md).
- Retention / legal-hold purge policy (#18).
- Closure of #16 (denied-path production wiring is PR #110; remaining instrumentation and owner review outstanding).
