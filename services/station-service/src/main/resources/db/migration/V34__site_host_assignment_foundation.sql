-- HOST-01: explicit site-host assignments (not all CPO sites).
-- Read-only operational pilot precedes finance; revenue views stay gated off.

CREATE TABLE site_host_assignments (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64) NOT NULL REFERENCES sites(id),
    user_id VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    assigned_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    assigned_by VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_site_host_user_id
        CHECK (length(trim(user_id)) > 0),
    CONSTRAINT chk_site_host_assigned_by
        CHECK (length(trim(assigned_by)) > 0),
    CONSTRAINT chk_site_host_status
        CHECK (status IN ('ACTIVE', 'REVOKED')),
    CONSTRAINT chk_site_host_revoke_consistency
        CHECK (
            (status = 'ACTIVE' AND revoked_at IS NULL)
            OR (status = 'REVOKED' AND revoked_at IS NOT NULL)
        ),
    CONSTRAINT uq_site_host_assignment
        UNIQUE (organization_id, site_id, user_id)
);

CREATE INDEX idx_site_host_assignments_user_active
    ON site_host_assignments (organization_id, user_id, status);

CREATE INDEX idx_site_host_assignments_site_active
    ON site_host_assignments (organization_id, site_id, status);

COMMENT ON TABLE site_host_assignments IS
    'HOST-01 explicit site-host assignment; authorize assigned sites only, not all CPO records.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE site_host_assignments TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE site_host_assignments FROM voltgrid_station_runtime;
    END IF;
END
$$;
