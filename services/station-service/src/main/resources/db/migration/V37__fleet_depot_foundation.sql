-- FLT-01: tenant-scoped fleet/depot hierarchy and assignments.
-- Historical session/cost attribution must not change on reassignment.
-- Readiness requires telemetry; finance/cost views stay gated separately.

CREATE TABLE fleets (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    name VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_fleet_name CHECK (length(trim(name)) > 0),
    CONSTRAINT chk_fleet_status CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    CONSTRAINT uq_fleet_org_name UNIQUE (organization_id, name)
);

CREATE TABLE fleet_depots (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    fleet_id VARCHAR(64) NOT NULL REFERENCES fleets(id),
    site_id VARCHAR(64) NOT NULL REFERENCES sites(id),
    name VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_fleet_depot_name CHECK (length(trim(name)) > 0),
    CONSTRAINT chk_fleet_depot_status CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    CONSTRAINT uq_fleet_depot_site UNIQUE (fleet_id, site_id)
);

CREATE TABLE fleet_memberships (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    fleet_id VARCHAR(64) NOT NULL REFERENCES fleets(id),
    user_id VARCHAR(255) NOT NULL,
    role VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_fleet_membership_user CHECK (length(trim(user_id)) > 0),
    CONSTRAINT chk_fleet_membership_role CHECK (role IN ('FLEET_ADMIN', 'FLEET_DISPATCHER', 'FLEET_VIEWER')),
    CONSTRAINT chk_fleet_membership_status CHECK (status IN ('ACTIVE', 'REVOKED')),
    CONSTRAINT uq_fleet_membership UNIQUE (fleet_id, user_id)
);

CREATE TABLE fleet_vehicle_assignments (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    fleet_id VARCHAR(64) NOT NULL REFERENCES fleets(id),
    vehicle_id VARCHAR(64) NOT NULL,
    driver_subject_id VARCHAR(255),
    depot_id VARCHAR(64) REFERENCES fleet_depots(id),
    effective_from TIMESTAMPTZ NOT NULL,
    effective_to TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_fleet_vehicle_id CHECK (length(trim(vehicle_id)) > 0),
    CONSTRAINT chk_fleet_assignment_window
        CHECK (effective_to IS NULL OR effective_to >= effective_from)
);

CREATE INDEX idx_fleets_org ON fleets (organization_id, status);
CREATE INDEX idx_fleet_depots_fleet ON fleet_depots (fleet_id, status);
CREATE INDEX idx_fleet_memberships_user ON fleet_memberships (organization_id, user_id, status);
CREATE INDEX idx_fleet_vehicle_assignments_fleet
    ON fleet_vehicle_assignments (fleet_id, vehicle_id, effective_from DESC);

COMMENT ON TABLE fleets IS 'FLT-01 tenant-scoped fleets.';
COMMENT ON TABLE fleet_vehicle_assignments IS
    'FLT-01 vehicle/driver/depot assignments with effective periods; history immutable.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE fleets TO voltgrid_station_runtime;
        GRANT SELECT, INSERT, UPDATE ON TABLE fleet_depots TO voltgrid_station_runtime;
        GRANT SELECT, INSERT, UPDATE ON TABLE fleet_memberships TO voltgrid_station_runtime;
        GRANT SELECT, INSERT, UPDATE ON TABLE fleet_vehicle_assignments TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE fleets FROM voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE fleet_depots FROM voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE fleet_memberships FROM voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE fleet_vehicle_assignments FROM voltgrid_station_runtime;
    END IF;
END
$$;
