-- AUTH-01: tenant-scoped token lifecycle. Fingerprints only — never persist raw RFID.
-- Existing rows quarantine under org_unscoped_legacy until re-issued under a real org.

ALTER TABLE authorization_tokens
    ADD COLUMN organization_id VARCHAR(64) NOT NULL DEFAULT 'org_unscoped_legacy',
    ADD COLUMN assigned_user_id VARCHAR(128),
    ADD COLUMN assigned_vehicle_id VARCHAR(128),
    ADD COLUMN display_label VARCHAR(128),
    ADD COLUMN token_suffix VARCHAR(8),
    ADD COLUMN revoked_at TIMESTAMPTZ;

ALTER TABLE authorization_tokens
    ALTER COLUMN organization_id DROP DEFAULT;

CREATE INDEX idx_authorization_tokens_organization
    ON authorization_tokens (organization_id);

COMMENT ON COLUMN authorization_tokens.organization_id IS 'Owning tenant; org_unscoped_legacy means pre-AUTH-01 quarantine.';
COMMENT ON COLUMN authorization_tokens.token_suffix IS 'Non-secret masked suffix for operator display; never the full token.';
COMMENT ON COLUMN authorization_tokens.assigned_user_id IS 'Optional user binding; null means unassigned.';
COMMENT ON COLUMN authorization_tokens.assigned_vehicle_id IS 'Optional vehicle binding; null means unassigned.';

CREATE TABLE authorization_token_audit_events (
    id UUID PRIMARY KEY,
    token_id UUID NOT NULL REFERENCES authorization_tokens (id),
    organization_id VARCHAR(64) NOT NULL,
    actor_id VARCHAR(128) NOT NULL,
    action VARCHAR(32) NOT NULL,
    token_fingerprint VARCHAR(64) NOT NULL,
    detail VARCHAR(512),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_authorization_token_audit_action
        CHECK (action IN ('ISSUED', 'ASSIGNED', 'REVOKED'))
);

CREATE INDEX idx_authorization_token_audit_token
    ON authorization_token_audit_events (token_id, created_at);

COMMENT ON TABLE authorization_token_audit_events IS 'Append-oriented token lifecycle audit; no raw RFID.';
