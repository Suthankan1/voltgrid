# VG-202 / SEC-04 — Restricted runtime database login

- **Issue**: [#16](https://github.com/Suthankan1/voltgrid/issues/16)
- **Branch**: `remediation/vg-202-runtime-db-login`
- **Migration**: `V26__station_runtime_minimum_privileges.sql`
- **Preserves**: V17 append-only trigger, V25 `voltgrid_station_runtime` role, denied-path wiring from #110/#112

## Capability

Separates the Flyway migration owner from the Station application LOGIN.

| Identity | Purpose |
| --- | --- |
| Migration owner (`STATION_FLYWAY_USER`) | Owns schema objects and applies Flyway |
| `voltgrid_station_runtime` | NOLOGIN privilege bundle |
| Application LOGIN (`STATION_DB_USER`) | Inherits the runtime bundle for traffic |

V26 grants minimum `SELECT/INSERT/UPDATE/DELETE` on operational Station tables, `SELECT` on `transaction_integrity_status`, and sequence `USAGE`. Audit remains `SELECT/INSERT` only with `UPDATE/DELETE/TRUNCATE` revoked. `flyway_schema_history` is revoked from the runtime bundle. `CREATE` on schema `public` is revoked from the runtime role.

Local bootstrap: `infrastructure/local/postgres/init-station-roles.sql` creates `voltgrid_station_migrator` and `voltgrid_station_app`. V26 grants the runtime role to `voltgrid_station_app` when that LOGIN exists.

Managed PostgreSQL note: hosts that disallow `CREATE ROLE` in migrations can pre-create `voltgrid_station_runtime`; the migration is idempotent. Migration owners with `CREATEROLE` can create the role but cannot toggle `SUPERUSER` attributes afterward—attributes are set only at `CREATE ROLE` time.

## Tests

| Test | Result |
| --- | --- |
| `RestrictedRuntimeLoginIntegrationTests.applicationStartsAndOperatesUnderRestrictedRuntimeLogin` | Pass — Spring Boot starts with real runtime LOGIN (`current_user`), inserts org + audit, redacts metadata, denies audit rewrite and Flyway history writes |
| `RestrictedRuntimeLoginIntegrationTests.deniedAuditSurvivesAndTenantScopeExcludesForeignOrganization` | Pass — denied/success events recorded; tenant-scoped audit page excludes foreign org |
| `AdministrativeAuditRuntimeRoleTests` | Pass — preserved |
| `HistoricalStationMigrationTests.freshInstallValidates` | Pass — current version `26` |

## Not claimed

- Retention / legal-hold purge policy (#18).
- Closure of #16 (remaining instrumentation for future tariffs/refunds, owner review).
- Production deployment of the new compose credentials (owner applies).
