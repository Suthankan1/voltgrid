# ENG-202-13 — Restricted runtime database identities

| Field | Value |
| --- | --- |
| Task | `ENG-202-13` / #590 |
| Parent | #4 |
| Tested SHA | `005fa0a4fdc657597c74c944c1b59da22f63625a` (signed) |
| Candidate base | `7809cff0fe9413446d93f0ca8fcad63af152d75c` (`origin/main` after #1194) |
| Credit | VG-202 SEC-04 [`10-audit-runtime-database-role.md`](../../verification/vg-202/final-acceptance/10-audit-runtime-database-role.md), [`11-restricted-runtime-database-login.md`](../../verification/vg-202/final-acceptance/11-restricted-runtime-database-login.md); ADR 0018 BFF runtime grants; local bootstrap `infrastructure/local/postgres/init-station-roles.sql` |

## Acceptance mapping

| Criterion | Implementation | Evidence |
| --- | --- | --- |
| Start Station on intended runtime DB login | Spring Boot datasource = real LOGIN inheriting `voltgrid_station_runtime`; Flyway uses a separate migrator (`RestrictedRuntimeLoginIntegrationTests`) | Boots with `current_user` = runtime LOGIN; `pg_has_role(..., 'voltgrid_station_runtime', 'MEMBER')`; not superuser |
| Prove least privilege / forbidden audit mutation | V25/V26 grants + V17 append-only trigger; runtime `SELECT`/`INSERT` only on `administrative_audit_events` | `AdministrativeAuditRuntimeRoleTests` (privilege + trigger); RestrictedRuntime denies `UPDATE`/`DELETE`/`TRUNCATE` and Flyway history writes |
| Prove forbidden DDL | V26 `REVOKE CREATE ON SCHEMA public FROM voltgrid_station_runtime` | New assertions: `has_schema_privilege(..., 'CREATE')` is false; `CREATE TABLE runtime_ddl_probe` → permission denied |
| BFF runtime logins (Driver/Operator) | ADR 0018: migration role vs runtime LOGIN with `EXECUTE` on contract functions only | `test_runtime_has_no_direct_table_access_and_rejects_stale_snapshots`; `test-postgres-runtime.mjs` (6/0/0) including inaccessible-session fail-closed |
| Authorization / Operations services | Optional `voltgrid_authorization_runtime` / `voltgrid_operations_runtime` grant hooks when the NOLOGIN role pre-exists | No local init SQL or Spring Boot “boot under runtime LOGIN” suite equivalent to Station; compose still uses shared `voltgrid` for those services — limitation below |

## Station identity split (source)

| Identity | Role |
| --- | --- |
| Migration owner (`STATION_FLYWAY_USER` / `voltgrid_station_migrator`) | Owns schema; applies Flyway |
| `voltgrid_station_runtime` | NOLOGIN privilege bundle (V25/V26; later table grants e.g. V67 remote-start allocator) |
| Application LOGIN (`STATION_DB_USER` / `voltgrid_station_app`) | Inherits runtime bundle for traffic |

Local compose wires `STATION_DB_USER=voltgrid_station_app` and `STATION_FLYWAY_USER=voltgrid_station_migrator` with `init-station-roles.sql`.

## Commands

```sh
cd services/station-service
./mvnw -Dtest=RestrictedRuntimeLoginIntegrationTests,AdministrativeAuditRuntimeRoleTests test
# → RestrictedRuntimeLoginIntegrationTests 3/0/0
# → AdministrativeAuditRuntimeRoleTests 2/0/0

./mvnw -Dtest=HistoricalStationMigrationTests#freshInstallValidates test
# → 1/0/0 (fresh install through v68)

# From repository root
python3 integration-tests/browser-sessions/test-postgres-store.py -v
# → 5/0/0 (includes runtime table-access denial)

node --test integration-tests/browser-sessions/test-postgres-runtime.mjs
# → 6/0/0
```

Artifacts: `/opt/cursor/artifacts/eng-202-13-station-runtime-db-ddl.log`, `/opt/cursor/artifacts/eng-202-13-station-migration.log`, `/opt/cursor/artifacts/eng-202-13-browser-session-roles.log`, `/opt/cursor/artifacts/eng-202-13-browser-runtime.log`

## Changes in this delivery

- `RestrictedRuntimeLoginIntegrationTests` — lock schema `CREATE` denial and `CREATE TABLE` failure under the runtime LOGIN
- Evidence document (Station + BFF credit; Auth/Ops limitation)

## Limitations

- Authorization Service and Operations Service do not yet create/bootstrap dedicated runtime LOGIN roles in local compose the way Station does; migrations only grant when `voltgrid_*_runtime` already exists. No `RestrictedRuntimeLoginIntegrationTests` equivalents for those services on this tip.
- Production credential cutover and managed-PostgreSQL role pre-creation remain owner/ops gates (not claimed here).
- Terraform/AWS apply and hosted production DB identity verification are out of scope (plan-only residual docs only).
- Tracker ledger deferred (exclusive writer).
- Independent human review still required.
