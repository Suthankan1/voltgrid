-- Expand voltgrid_station_runtime to the minimum privileges required for Station Service
-- application traffic. Table ownership and Flyway history remain with the migration principal.
-- administrative_audit_events stays append/read-only at the privilege layer (see V17/V25).
--
-- Managed PostgreSQL note: some hosts require operators to pre-create roles. This migration
-- is idempotent when voltgrid_station_runtime already exists.

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        -- CREATEROLE principals (migration owners) can create this role; they cannot
        -- ALTER SUPERUSER attributes afterward on managed PostgreSQL.
        CREATE ROLE voltgrid_station_runtime NOLOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE INHERIT;
    END IF;
END
$$;

GRANT USAGE ON SCHEMA public TO voltgrid_station_runtime;
REVOKE CREATE ON SCHEMA public FROM voltgrid_station_runtime;

-- Operational tables: DML without TRUNCATE / DDL.
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE
    charging_stations,
    station_connectors,
    charging_transactions,
    transaction_meter_samples,
    transaction_event_receipts,
    outbox_events,
    organizations,
    sites,
    organization_memberships,
    station_credentials,
    station_meter_values,
    station_commands,
    station_command_dispatches
TO voltgrid_station_runtime;

REVOKE TRUNCATE ON TABLE
    charging_stations,
    station_connectors,
    charging_transactions,
    transaction_meter_samples,
    transaction_event_receipts,
    outbox_events,
    organizations,
    sites,
    organization_memberships,
    station_credentials,
    station_meter_values,
    station_commands,
    station_command_dispatches,
    administrative_audit_events
FROM voltgrid_station_runtime;

-- Audit remains append + read only.
GRANT SELECT, INSERT ON TABLE administrative_audit_events TO voltgrid_station_runtime;
REVOKE UPDATE, DELETE, TRUNCATE ON TABLE administrative_audit_events FROM voltgrid_station_runtime;

-- Integrity view is read-only for the application.
GRANT SELECT ON TABLE transaction_integrity_status TO voltgrid_station_runtime;

-- BIGSERIAL writers need sequence usage.
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO voltgrid_station_runtime;

-- Runtime must not manage schema history.
REVOKE ALL ON TABLE flyway_schema_history FROM voltgrid_station_runtime;

-- Optional local/compose application LOGIN created by infrastructure bootstrap.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_app') THEN
        GRANT voltgrid_station_runtime TO voltgrid_station_app;
    END IF;
END
$$;
