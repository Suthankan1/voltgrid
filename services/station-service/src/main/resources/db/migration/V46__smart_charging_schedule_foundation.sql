-- ENR-02: departure/tariff-aware smart charging schedules.
-- Live profile dispatch stays DISABLED; readiness is never guaranteed.

CREATE TABLE smart_charging_schedules (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64) NOT NULL REFERENCES sites(id),
    station_id VARCHAR(255) NOT NULL,
    evse_id INT NOT NULL,
    vehicle_id VARCHAR(64),
    departure_at TIMESTAMPTZ NOT NULL,
    energy_need_wh BIGINT NOT NULL,
    site_limit_amps INT NOT NULL,
    planned_amps INT NOT NULL,
    status VARCHAR(32) NOT NULL,
    feasibility_note TEXT NOT NULL,
    readiness_guaranteed BOOLEAN NOT NULL DEFAULT FALSE,
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_scs_evse CHECK (evse_id > 0),
    CONSTRAINT chk_scs_energy CHECK (energy_need_wh > 0),
    CONSTRAINT chk_scs_site_limit CHECK (site_limit_amps > 0),
    CONSTRAINT chk_scs_planned_amps CHECK (planned_amps > 0 AND planned_amps <= site_limit_amps),
    CONSTRAINT chk_scs_version CHECK (version >= 1),
    CONSTRAINT chk_scs_readiness_gate CHECK (readiness_guaranteed = FALSE),
    CONSTRAINT chk_scs_status CHECK (status IN (
        'DRAFT',
        'FEASIBLE',
        'INFEASIBLE',
        'SUPERSEDED',
        'CANCELED'
    )),
    CONSTRAINT chk_scs_feasibility CHECK (length(trim(feasibility_note)) > 0)
);

CREATE INDEX idx_scs_site ON smart_charging_schedules (site_id, status, departure_at);
CREATE INDEX idx_scs_station ON smart_charging_schedules (station_id, evse_id, created_at DESC);

COMMENT ON TABLE smart_charging_schedules IS
    'ENR-02 smart charging schedules; readiness_guaranteed always false; dispatch DISABLED.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE smart_charging_schedules TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE smart_charging_schedules FROM voltgrid_station_runtime;
    END IF;
END
$$;
