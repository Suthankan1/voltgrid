-- ENR-04: demand response / V2G enrollment foundation.
-- Grid export and live bidirectional dispatch stay DISABLED.

CREATE TABLE v2g_program_enrollments (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64) NOT NULL REFERENCES sites(id),
    station_id VARCHAR(255) NOT NULL,
    evse_id INT NOT NULL,
    vehicle_id VARCHAR(64),
    utility_program_id VARCHAR(128) NOT NULL,
    vehicle_compatible BOOLEAN NOT NULL DEFAULT FALSE,
    evse_compatible BOOLEAN NOT NULL DEFAULT FALSE,
    protocol_supports_bidirectional BOOLEAN NOT NULL DEFAULT FALSE,
    driver_opt_in BOOLEAN NOT NULL DEFAULT FALSE,
    export_limit_watts INT NOT NULL,
    planned_export_watts INT NOT NULL,
    status VARCHAR(32) NOT NULL,
    grid_export_authorized BOOLEAN NOT NULL DEFAULT FALSE,
    rationale TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_v2g_evse CHECK (evse_id > 0),
    CONSTRAINT chk_v2g_export_limit CHECK (export_limit_watts >= 0),
    CONSTRAINT chk_v2g_planned_export CHECK (planned_export_watts >= 0 AND planned_export_watts <= export_limit_watts),
    CONSTRAINT chk_v2g_version CHECK (version >= 1),
    CONSTRAINT chk_v2g_export_gate CHECK (grid_export_authorized = FALSE),
    CONSTRAINT chk_v2g_status CHECK (status IN (
        'DRAFT',
        'OPT_IN_RECORDED',
        'REJECTED',
        'SUPERSEDED',
        'CANCELED'
    )),
    CONSTRAINT chk_v2g_rationale CHECK (length(trim(rationale)) > 0)
);

CREATE INDEX idx_v2g_site_status ON v2g_program_enrollments (site_id, status, created_at DESC);

COMMENT ON TABLE v2g_program_enrollments IS
    'ENR-04 V2G/demand-response enrollments; grid_export_authorized always false.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE v2g_program_enrollments TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE v2g_program_enrollments FROM voltgrid_station_runtime;
    END IF;
END
$$;
