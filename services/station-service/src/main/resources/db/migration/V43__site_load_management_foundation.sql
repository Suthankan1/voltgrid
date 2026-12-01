-- ENR-01: site import limits and static EVSE allocations.
-- Dynamic remote load control stays DISABLED; local electrical safety always wins.

CREATE TABLE site_import_limits (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64) NOT NULL REFERENCES sites(id),
    version INT NOT NULL,
    limit_amps INT NOT NULL,
    phase_count INT NOT NULL DEFAULT 3,
    source VARCHAR(128) NOT NULL,
    approved_by VARCHAR(255) NOT NULL,
    effective_from TIMESTAMPTZ NOT NULL,
    effective_to TIMESTAMPTZ,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_import_version CHECK (version >= 1),
    CONSTRAINT chk_import_limit_amps CHECK (limit_amps > 0),
    CONSTRAINT chk_import_phase_count CHECK (phase_count IN (1, 3)),
    CONSTRAINT chk_import_source CHECK (length(trim(source)) > 0),
    CONSTRAINT chk_import_approved_by CHECK (length(trim(approved_by)) > 0),
    CONSTRAINT chk_import_window CHECK (effective_to IS NULL OR effective_to > effective_from),
    CONSTRAINT chk_import_status CHECK (status IN ('ACTIVE', 'SUPERSEDED', 'DISABLED')),
    CONSTRAINT uq_import_limit_version UNIQUE (site_id, version)
);

CREATE TABLE site_static_load_allocations (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64) NOT NULL REFERENCES sites(id),
    import_limit_id VARCHAR(64) NOT NULL REFERENCES site_import_limits(id),
    station_id VARCHAR(255) NOT NULL,
    evse_id INT NOT NULL,
    allocated_amps INT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_alloc_evse CHECK (evse_id > 0),
    CONSTRAINT chk_alloc_amps CHECK (allocated_amps > 0),
    CONSTRAINT uq_alloc_evse UNIQUE (site_id, station_id, evse_id, import_limit_id)
);

CREATE INDEX idx_import_limits_site ON site_import_limits (site_id, status, version DESC);
CREATE INDEX idx_static_alloc_site ON site_static_load_allocations (site_id, import_limit_id);

COMMENT ON TABLE site_import_limits IS 'ENR-01 verified site import limits; electrical partner approved.';
COMMENT ON TABLE site_static_load_allocations IS
    'ENR-01 static EVSE amp allocations; aggregate must not exceed import limit.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE site_import_limits TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE site_import_limits FROM voltgrid_station_runtime;
        GRANT SELECT, INSERT, UPDATE ON TABLE site_static_load_allocations TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE site_static_load_allocations FROM voltgrid_station_runtime;
    END IF;
END
$$;
