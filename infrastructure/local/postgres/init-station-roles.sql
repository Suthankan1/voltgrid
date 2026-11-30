-- Local bootstrap identities for Station Service.
-- The migration principal owns schema objects. The application LOGIN inherits
-- voltgrid_station_runtime privileges after Flyway V25/V26. Role membership is
-- applied by the companion grant script after migrations (see compose notes).

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_migrator') THEN
        CREATE ROLE voltgrid_station_migrator LOGIN PASSWORD 'voltgrid_migrator_dev' CREATEROLE NOSUPERUSER;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_app') THEN
        CREATE ROLE voltgrid_station_app LOGIN PASSWORD 'voltgrid_app_dev' NOSUPERUSER NOCREATEDB NOCREATEROLE;
    END IF;
END
$$;

GRANT CONNECT ON DATABASE voltgrid_station TO voltgrid_station_migrator;
GRANT CONNECT ON DATABASE voltgrid_station TO voltgrid_station_app;
GRANT ALL ON SCHEMA public TO voltgrid_station_migrator;
ALTER SCHEMA public OWNER TO voltgrid_station_migrator;
