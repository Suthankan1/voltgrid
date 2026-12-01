-- INT-03: partner API clients and webhook subscriptions (sandbox).
-- Live partner traffic and webhook delivery stay DISABLED.

CREATE TABLE partner_api_clients (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    client_key_id VARCHAR(128) NOT NULL,
    key_fingerprint_sha256 VARCHAR(64) NOT NULL,
    scopes TEXT NOT NULL,
    quota_per_minute INT NOT NULL,
    status VARCHAR(32) NOT NULL,
    live_traffic_authorized BOOLEAN NOT NULL DEFAULT FALSE,
    note TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_pac_fingerprint UNIQUE (key_fingerprint_sha256),
    CONSTRAINT chk_pac_fingerprint CHECK (key_fingerprint_sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT chk_pac_quota CHECK (quota_per_minute > 0 AND quota_per_minute <= 120),
    CONSTRAINT chk_pac_version CHECK (version >= 1),
    CONSTRAINT chk_pac_live_gate CHECK (live_traffic_authorized = FALSE),
    CONSTRAINT chk_pac_status CHECK (status IN ('DRAFT', 'SANDBOX_READY', 'REVOKED', 'SUPERSEDED')),
    CONSTRAINT chk_pac_note CHECK (length(trim(note)) > 0)
);

CREATE INDEX idx_pac_org_status ON partner_api_clients (organization_id, status, created_at DESC);

CREATE TABLE partner_webhook_subscriptions (
    id VARCHAR(64) PRIMARY KEY,
    organization_id VARCHAR(64) NOT NULL REFERENCES organizations(id),
    client_id VARCHAR(64) NOT NULL REFERENCES partner_api_clients(id),
    target_url TEXT NOT NULL,
    signing_secret_fingerprint_sha256 VARCHAR(64) NOT NULL,
    event_types TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    live_delivery_authorized BOOLEAN NOT NULL DEFAULT FALSE,
    note TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_pwh_fingerprint CHECK (signing_secret_fingerprint_sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT chk_pwh_version CHECK (version >= 1),
    CONSTRAINT chk_pwh_live_gate CHECK (live_delivery_authorized = FALSE),
    CONSTRAINT chk_pwh_status CHECK (status IN ('DRAFT', 'SANDBOX_READY', 'DISABLED', 'SUPERSEDED')),
    CONSTRAINT chk_pwh_note CHECK (length(trim(note)) > 0)
);

CREATE INDEX idx_pwh_org_status ON partner_webhook_subscriptions (organization_id, status, created_at DESC);

CREATE TABLE partner_api_idempotency_keys (
    organization_id VARCHAR(64) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (organization_id, idempotency_key)
);

COMMENT ON TABLE partner_api_clients IS
    'INT-03 sandbox partner API clients; live_traffic_authorized always false.';
COMMENT ON TABLE partner_webhook_subscriptions IS
    'INT-03 sandbox webhook subscriptions; live_delivery_authorized always false.';

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'voltgrid_station_runtime') THEN
        GRANT SELECT, INSERT, UPDATE ON TABLE partner_api_clients TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE partner_api_clients FROM voltgrid_station_runtime;
        GRANT SELECT, INSERT, UPDATE ON TABLE partner_webhook_subscriptions TO voltgrid_station_runtime;
        REVOKE DELETE, TRUNCATE ON TABLE partner_webhook_subscriptions FROM voltgrid_station_runtime;
        GRANT SELECT, INSERT ON TABLE partner_api_idempotency_keys TO voltgrid_station_runtime;
        REVOKE UPDATE, DELETE, TRUNCATE ON TABLE partner_api_idempotency_keys FROM voltgrid_station_runtime;
    END IF;
END
$$;
