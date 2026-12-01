-- ADM-01: versioned EMSP/CPO compliance authority registry (synthetic until counsel verifies).
-- Commercial activation must consult these records; missing/expired/unverified blocks activation.

CREATE TABLE compliance_authority_records (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64) REFERENCES sites(id),
    station_id VARCHAR(255) REFERENCES charging_stations(id),
    authority_type VARCHAR(32) NOT NULL,
    issuer VARCHAR(255) NOT NULL,
    evidence_reference VARCHAR(512) NOT NULL,
    legal_source_id VARCHAR(64) NOT NULL,
    effective_from TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ,
    review_status VARCHAR(32) NOT NULL,
    reviewer_id VARCHAR(255),
    version INTEGER NOT NULL,
    supersedes_id VARCHAR(64) REFERENCES compliance_authority_records(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_compliance_authority_type
        CHECK (authority_type IN ('CPO_AUTHORITY', 'EMSP_REGISTRATION', 'EXEMPTION')),
    CONSTRAINT chk_compliance_review_status
        CHECK (review_status IN ('DRAFT', 'PENDING_REVIEW', 'ACTIVE', 'REJECTED', 'REVOKED', 'EXPIRED')),
    CONSTRAINT chk_compliance_scope_not_empty
        CHECK (organization_id IS NOT NULL),
    CONSTRAINT uq_compliance_authority_version
        UNIQUE (organization_id, authority_type, version)
);

CREATE INDEX idx_compliance_authority_org_status
    ON compliance_authority_records (organization_id, review_status, expires_at);

CREATE INDEX idx_compliance_authority_site
    ON compliance_authority_records (site_id)
    WHERE site_id IS NOT NULL;

CREATE INDEX idx_compliance_authority_station
    ON compliance_authority_records (station_id)
    WHERE station_id IS NOT NULL;

-- Runtime DML for the new registry (role created in V26).
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE compliance_authority_records TO voltgrid_station_runtime;
        REVOKE TRUNCATE ON TABLE compliance_authority_records FROM voltgrid_station_runtime;
    END IF;
END
$$;
