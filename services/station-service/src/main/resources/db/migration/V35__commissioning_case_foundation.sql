-- HOST-02: versioned site survey / commissioning cases and immutable evidence refs.
-- Activation stays gated server-side; no fabricated manufacturer data or default approval.
-- CommercialActivationGate / payments / partner / OCPI remain separately disabled.

CREATE TABLE commissioning_cases (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    site_id VARCHAR(64) NOT NULL REFERENCES sites(id),
    case_key VARCHAR(128) NOT NULL,
    version INT NOT NULL,
    status VARCHAR(32) NOT NULL,
    capacity_kw NUMERIC(12, 3),
    checklist_version VARCHAR(64) NOT NULL,
    technician_user_id VARCHAR(255),
    reviewer_user_id VARCHAR(255),
    rejection_reason VARCHAR(512),
    submitted_at TIMESTAMPTZ,
    reviewed_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_commissioning_case_key
        CHECK (length(trim(case_key)) > 0),
    CONSTRAINT chk_commissioning_case_version
        CHECK (version >= 1),
    CONSTRAINT chk_commissioning_case_status
        CHECK (status IN (
            'DRAFT',
            'SUBMITTED',
            'APPROVED',
            'REJECTED',
            'EXPIRED'
        )),
    CONSTRAINT uq_commissioning_case_version
        UNIQUE (organization_id, site_id, case_key, version)
);

CREATE INDEX idx_commissioning_cases_site_status
    ON commissioning_cases (organization_id, site_id, status);

CREATE TABLE commissioning_evidence (
    id VARCHAR(64) PRIMARY KEY,
    case_id VARCHAR(64) NOT NULL REFERENCES commissioning_cases(id),
    evidence_type VARCHAR(64) NOT NULL,
    reference_uri VARCHAR(1024) NOT NULL,
    content_sha256 VARCHAR(64),
    recorded_by VARCHAR(255) NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_commissioning_evidence_type
        CHECK (evidence_type IN (
            'SITE_SURVEY',
            'ELECTRICAL_APPROVAL',
            'HARDWARE_CAPABILITY',
            'METER_CALIBRATION',
            'INSTALLATION_PHOTO',
            'ACCEPTANCE_SIGN_OFF'
        )),
    CONSTRAINT chk_commissioning_evidence_ref
        CHECK (length(trim(reference_uri)) > 0),
    CONSTRAINT chk_commissioning_evidence_by
        CHECK (length(trim(recorded_by)) > 0),
    CONSTRAINT uq_commissioning_evidence_case_type
        UNIQUE (case_id, evidence_type)
);

CREATE INDEX idx_commissioning_evidence_case
    ON commissioning_evidence (case_id);

COMMENT ON TABLE commissioning_cases IS
    'HOST-02 versioned commissioning cases; prior versions immutable.';
COMMENT ON TABLE commissioning_evidence IS
    'HOST-02 evidence references only (no blob store); immutable per case version.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE commissioning_cases TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE commissioning_cases FROM voltgrid_station_runtime;
        GRANT SELECT, INSERT ON TABLE commissioning_evidence TO voltgrid_station_runtime;
        REVOKE UPDATE, DELETE, TRUNCATE ON TABLE commissioning_evidence FROM voltgrid_station_runtime;
    END IF;
END
$$;
