-- DRV-07: charging-aware route plan requests.
-- Live licensed routing provider stays DISABLED; no guaranteed arrival SoC/availability.

CREATE TABLE route_plan_requests (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    driver_subject_id VARCHAR(255) NOT NULL,
    origin_lat NUMERIC(9, 6) NOT NULL,
    origin_lon NUMERIC(9, 6) NOT NULL,
    dest_lat NUMERIC(9, 6) NOT NULL,
    dest_lon NUMERIC(9, 6) NOT NULL,
    vehicle_id VARCHAR(64),
    connector_type VARCHAR(64),
    location_consent BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(32) NOT NULL,
    uncertainty_note TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_route_driver CHECK (length(trim(driver_subject_id)) > 0),
    CONSTRAINT chk_route_origin_lat CHECK (origin_lat >= -90 AND origin_lat <= 90),
    CONSTRAINT chk_route_origin_lon CHECK (origin_lon >= -180 AND origin_lon <= 180),
    CONSTRAINT chk_route_dest_lat CHECK (dest_lat >= -90 AND dest_lat <= 90),
    CONSTRAINT chk_route_dest_lon CHECK (dest_lon >= -180 AND dest_lon <= 180),
    CONSTRAINT chk_route_status CHECK (status IN (
        'REJECTED_NO_CONSENT',
        'REJECTED_INCOMPATIBLE',
        'REJECTED_NO_COVERAGE',
        'REJECTED_PROVIDER_DISABLED',
        'PLANNED_SYNTHETIC',
        'FAILED_PROVIDER'
    )),
    CONSTRAINT chk_route_uncertainty CHECK (length(trim(uncertainty_note)) > 0)
);

CREATE TABLE route_plan_stops (
    id VARCHAR(64) PRIMARY KEY,
    route_request_id VARCHAR(64) NOT NULL REFERENCES route_plan_requests(id),
    sequence_no INT NOT NULL,
    station_id VARCHAR(255),
    stop_lat NUMERIC(9, 6) NOT NULL,
    stop_lon NUMERIC(9, 6) NOT NULL,
    freshness_status VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    estimated_stop_minutes INT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_route_stop_seq CHECK (sequence_no >= 0),
    CONSTRAINT chk_route_stop_lat CHECK (stop_lat >= -90 AND stop_lat <= 90),
    CONSTRAINT chk_route_stop_lon CHECK (stop_lon >= -180 AND stop_lon <= 180),
    CONSTRAINT chk_route_stop_freshness CHECK (freshness_status IN ('FRESH', 'STALE', 'UNKNOWN', 'UNAVAILABLE')),
    CONSTRAINT uq_route_stop_seq UNIQUE (route_request_id, sequence_no)
);

CREATE INDEX idx_route_requests_driver ON route_plan_requests (organization_id, driver_subject_id, created_at DESC);

COMMENT ON TABLE route_plan_requests IS
    'DRV-07 route plans; synthetic only while licensed provider DISABLED; no SoC guarantee.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE route_plan_requests TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE route_plan_requests FROM voltgrid_station_runtime;
        GRANT SELECT, INSERT, UPDATE ON TABLE route_plan_stops TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE route_plan_stops FROM voltgrid_station_runtime;
    END IF;
END
$$;
