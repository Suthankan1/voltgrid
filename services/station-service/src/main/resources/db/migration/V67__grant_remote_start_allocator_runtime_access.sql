-- Station allocates and advances OCPP remote start identifiers under its runtime role.
GRANT SELECT, INSERT, UPDATE ON TABLE station_remote_start_id_counters TO voltgrid_station_runtime;
