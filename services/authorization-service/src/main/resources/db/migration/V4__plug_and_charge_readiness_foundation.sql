-- INT-04: Plug & Charge sandbox certificate readiness.
-- Production activation stays DISABLED; fingerprints only (no raw PEMs).

CREATE TABLE plug_and_charge_certificates (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL,
    kind VARCHAR(16) NOT NULL,
    subject_identity VARCHAR(255) NOT NULL,
    fingerprint_sha256 VARCHAR(64) NOT NULL,
    issuer_fingerprint_sha256 VARCHAR(64) NOT NULL,
    not_before TIMESTAMPTZ NOT NULL,
    not_after TIMESTAMPTZ NOT NULL,
    status VARCHAR(32) NOT NULL,
    chain_valid BOOLEAN NOT NULL DEFAULT FALSE,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    production_activated BOOLEAN NOT NULL DEFAULT FALSE,
    verification_note TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_pnc_fingerprint UNIQUE (fingerprint_sha256),
    CONSTRAINT chk_pnc_kind CHECK (kind IN ('CONTRACT', 'DEVICE')),
    CONSTRAINT chk_pnc_fingerprint CHECK (fingerprint_sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT chk_pnc_issuer_fingerprint CHECK (issuer_fingerprint_sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT chk_pnc_validity CHECK (not_after > not_before),
    CONSTRAINT chk_pnc_version CHECK (version >= 1),
    CONSTRAINT chk_pnc_activation_gate CHECK (production_activated = FALSE),
    CONSTRAINT chk_pnc_status CHECK (status IN (
        'PENDING_VERIFICATION',
        'VERIFIED_SANDBOX',
        'REJECTED',
        'EXPIRED',
        'REVOKED',
        'ROTATED',
        'SUPERSEDED'
    )),
    CONSTRAINT chk_pnc_note CHECK (length(trim(verification_note)) > 0)
);

CREATE INDEX idx_pnc_org_status ON plug_and_charge_certificates (organization_id, status, created_at DESC);
CREATE INDEX idx_pnc_subject ON plug_and_charge_certificates (subject_identity, kind);

COMMENT ON TABLE plug_and_charge_certificates IS
    'INT-04 Plug & Charge sandbox certificates; production_activated always false.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_authorization_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE plug_and_charge_certificates TO voltgrid_authorization_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE plug_and_charge_certificates FROM voltgrid_authorization_runtime;
    END IF;
END
$$;
