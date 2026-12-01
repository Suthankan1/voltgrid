-- Database-enforced remoteStartId allocation per station.
-- next_value is the last issued id; allocate bumps and returns the new value.

CREATE TABLE station_remote_start_id_counters (
    station_id VARCHAR(255) PRIMARY KEY,
    next_value BIGINT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_station_remote_start_id_next_value CHECK (next_value >= 0)
);
