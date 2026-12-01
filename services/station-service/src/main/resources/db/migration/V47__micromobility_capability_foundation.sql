-- MIC-01: two-/three-wheeler vehicle and connector capability model.
-- Battery swapping stays DISABLED until separately authorized.

CREATE TABLE micromobility_vehicle_profiles (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    driver_subject_id VARCHAR(255) NOT NULL,
    vehicle_class VARCHAR(32) NOT NULL,
    connector_type VARCHAR(64) NOT NULL,
    battery_capacity_wh BIGINT,
    max_charge_amps INT,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_mm_driver CHECK (length(trim(driver_subject_id)) > 0),
    CONSTRAINT chk_mm_class CHECK (vehicle_class IN ('TWO_WHEELER', 'THREE_WHEELER')),
    CONSTRAINT chk_mm_connector CHECK (length(trim(connector_type)) > 0),
    CONSTRAINT chk_mm_capacity CHECK (battery_capacity_wh IS NULL OR battery_capacity_wh > 0),
    CONSTRAINT chk_mm_amps CHECK (max_charge_amps IS NULL OR max_charge_amps > 0),
    CONSTRAINT chk_mm_status CHECK (status IN ('ACTIVE', 'ARCHIVED'))
);

CREATE TABLE micromobility_evse_capabilities (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    station_id VARCHAR(255) NOT NULL,
    evse_id INT NOT NULL,
    supported_vehicle_class VARCHAR(32) NOT NULL,
    connector_type VARCHAR(64) NOT NULL,
    supports_charging BOOLEAN NOT NULL DEFAULT TRUE,
    supports_battery_swap BOOLEAN NOT NULL DEFAULT FALSE,
    capability_source VARCHAR(128) NOT NULL,
    verified_at TIMESTAMPTZ,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_mm_evse CHECK (evse_id > 0),
    CONSTRAINT chk_mm_evse_class CHECK (supported_vehicle_class IN ('TWO_WHEELER', 'THREE_WHEELER')),
    CONSTRAINT chk_mm_evse_connector CHECK (length(trim(connector_type)) > 0),
    CONSTRAINT chk_mm_evse_source CHECK (length(trim(capability_source)) > 0),
    CONSTRAINT chk_mm_evse_swap_gate CHECK (supports_battery_swap = FALSE),
    CONSTRAINT chk_mm_evse_status CHECK (status IN ('ACTIVE', 'DISABLED', 'UNKNOWN')),
    CONSTRAINT uq_mm_evse_capability UNIQUE (station_id, evse_id, supported_vehicle_class, connector_type)
);

CREATE INDEX idx_mm_profiles_driver ON micromobility_vehicle_profiles (organization_id, driver_subject_id);
CREATE INDEX idx_mm_evse_station ON micromobility_evse_capabilities (station_id, evse_id);

COMMENT ON TABLE micromobility_vehicle_profiles IS
    'MIC-01 two/three-wheeler profiles; no passenger-car assumptions.';
COMMENT ON TABLE micromobility_evse_capabilities IS
    'MIC-01 EVSE micromobility capabilities; battery swap gated FALSE.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE micromobility_vehicle_profiles TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE micromobility_vehicle_profiles FROM voltgrid_station_runtime;
        GRANT SELECT, INSERT, UPDATE ON TABLE micromobility_evse_capabilities TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE micromobility_evse_capabilities FROM voltgrid_station_runtime;
    END IF;
END
$$;
