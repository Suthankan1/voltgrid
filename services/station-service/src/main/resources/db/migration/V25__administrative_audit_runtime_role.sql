-- Restricted runtime principal for application access to administrative_audit_events.
-- Table ownership and the V17 append-only trigger remain with the migration/owner principal.
-- The runtime role may append and read; UPDATE/DELETE/TRUNCATE are denied at the privilege layer.

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        CREATE ROLE voltgrid_station_runtime NOLOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE;
    END IF;
END
$$;

GRANT USAGE ON SCHEMA public TO voltgrid_station_runtime;

REVOKE ALL ON TABLE administrative_audit_events FROM PUBLIC;
GRANT SELECT, INSERT ON TABLE administrative_audit_events TO voltgrid_station_runtime;
REVOKE UPDATE, DELETE, TRUNCATE ON TABLE administrative_audit_events FROM voltgrid_station_runtime;
