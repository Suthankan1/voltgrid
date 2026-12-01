-- DRV-03: driver-owned vehicle profiles and governed catalogue references.
-- Compatibility is compatible/incompatible/unknown — never invent charge curve or range.
-- Catalogue entries require explicit provenance; unverified catalogue stays gated.

CREATE TABLE vehicle_catalogue_entries (
    id VARCHAR(64) PRIMARY KEY,
    make VARCHAR(128) NOT NULL,
    model VARCHAR(128) NOT NULL,
    model_year INT,
    connector_standard VARCHAR(64),
    power_type VARCHAR(8),
    catalogue_version VARCHAR(64) NOT NULL,
    provenance VARCHAR(128) NOT NULL,
    verification_status VARCHAR(32) NOT NULL DEFAULT 'UNVERIFIED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_vehicle_catalogue_make
        CHECK (length(trim(make)) > 0),
    CONSTRAINT chk_vehicle_catalogue_model
        CHECK (length(trim(model)) > 0),
    CONSTRAINT chk_vehicle_catalogue_power_type
        CHECK (power_type IS NULL OR power_type IN ('AC', 'DC')),
    CONSTRAINT chk_vehicle_catalogue_verification
        CHECK (verification_status IN ('UNVERIFIED', 'VERIFIED')),
    CONSTRAINT chk_vehicle_catalogue_version
        CHECK (length(trim(catalogue_version)) > 0),
    CONSTRAINT chk_vehicle_catalogue_provenance
        CHECK (length(trim(provenance)) > 0)
);

CREATE TABLE driver_vehicles (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    driver_subject_id VARCHAR(255) NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    connector_standard VARCHAR(64),
    power_type VARCHAR(8),
    catalogue_entry_id VARCHAR(64) REFERENCES vehicle_catalogue_entries(id),
    attribute_source VARCHAR(32) NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at TIMESTAMPTZ,
    CONSTRAINT chk_driver_vehicle_subject
        CHECK (length(trim(driver_subject_id)) > 0),
    CONSTRAINT chk_driver_vehicle_name
        CHECK (length(trim(display_name)) > 0),
    CONSTRAINT chk_driver_vehicle_power_type
        CHECK (power_type IS NULL OR power_type IN ('AC', 'DC')),
    CONSTRAINT chk_driver_vehicle_attribute_source
        CHECK (attribute_source IN ('USER_DECLARED', 'CATALOGUE_REF')),
    CONSTRAINT chk_driver_vehicle_status
        CHECK (status IN ('ACTIVE', 'DELETED')),
    CONSTRAINT chk_driver_vehicle_delete_consistency
        CHECK (
            (status = 'ACTIVE' AND deleted_at IS NULL)
            OR (status = 'DELETED' AND deleted_at IS NOT NULL)
        ),
    CONSTRAINT chk_driver_vehicle_catalogue_ref
        CHECK (
            (attribute_source = 'USER_DECLARED' AND catalogue_entry_id IS NULL)
            OR (attribute_source = 'CATALOGUE_REF' AND catalogue_entry_id IS NOT NULL)
        )
);

CREATE UNIQUE INDEX uq_driver_vehicles_default_active
    ON driver_vehicles (organization_id, driver_subject_id)
    WHERE is_default = TRUE AND status = 'ACTIVE';

CREATE INDEX idx_driver_vehicles_driver_active
    ON driver_vehicles (organization_id, driver_subject_id, status);

COMMENT ON TABLE vehicle_catalogue_entries IS
    'DRV-03 governed vehicle catalogue; UNVERIFIED until provenance review.';
COMMENT ON TABLE driver_vehicles IS
    'DRV-03 driver-owned vehicles; soft-delete preserves historical session ownership.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE vehicle_catalogue_entries TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE vehicle_catalogue_entries FROM voltgrid_station_runtime;
        GRANT SELECT, INSERT, UPDATE ON TABLE driver_vehicles TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE driver_vehicles FROM voltgrid_station_runtime;
    END IF;
END
$$;
