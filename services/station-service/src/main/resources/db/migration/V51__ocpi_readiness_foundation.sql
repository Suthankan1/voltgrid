-- INT-01: OCPI credentials / version negotiation sandbox.
-- Live partner module sync stays DISABLED.

CREATE TABLE ocpi_credential_handshakes (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    role VARCHAR(8) NOT NULL,
    partner_party_id VARCHAR(64) NOT NULL,
    target_version VARCHAR(16) NOT NULL,
    compat_221_requested BOOLEAN NOT NULL DEFAULT FALSE,
    token_a_fingerprint_sha256 VARCHAR(64) NOT NULL,
    token_c_fingerprint_sha256 VARCHAR(64),
    modules_advertised TEXT NOT NULL,
    modules_live_enabled TEXT NOT NULL DEFAULT '',
    status VARCHAR(32) NOT NULL,
    live_sync_authorized BOOLEAN NOT NULL DEFAULT FALSE,
    note TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_ocpi_role CHECK (role IN ('CPO', 'EMSP')),
    CONSTRAINT chk_ocpi_token_a CHECK (token_a_fingerprint_sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT chk_ocpi_token_c CHECK (
        token_c_fingerprint_sha256 IS NULL OR token_c_fingerprint_sha256 ~ '^[0-9a-f]{64}$'
    ),
    CONSTRAINT chk_ocpi_live_modules CHECK (modules_live_enabled = ''),
    CONSTRAINT chk_ocpi_live_gate CHECK (live_sync_authorized = FALSE),
    CONSTRAINT chk_ocpi_version CHECK (version >= 1),
    CONSTRAINT chk_ocpi_status CHECK (status IN (
        'DRAFT', 'SANDBOX_NEGOTIATED', 'REJECTED', 'REVOKED', 'SUPERSEDED'
    )),
    CONSTRAINT chk_ocpi_note CHECK (length(trim(note)) > 0)
);

CREATE INDEX idx_ocpi_org_status ON ocpi_credential_handshakes (organization_id, status, created_at DESC);

COMMENT ON TABLE ocpi_credential_handshakes IS
    'INT-01 OCPI sandbox credentials; live_sync_authorized always false; modules_live_enabled empty.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE ocpi_credential_handshakes TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE ocpi_credential_handshakes FROM voltgrid_station_runtime;
    END IF;
END
$$;
